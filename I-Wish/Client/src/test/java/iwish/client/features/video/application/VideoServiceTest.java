package iwish.client.features.video.application;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import iwish.client.core.navigation.VideoScreenArgs;
import iwish.client.core.network.FakeTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.common.video.DownloadVideoRequest;
import iwish.common.video.FinishVideoRequest;
import iwish.common.video.StartVideoRequest;
import iwish.common.video.VideoChunkData;
import iwish.common.video.VideoChunkRequest;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VideoServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void uploadVideo_splitsInto64KbChunksAndReportsProgress() throws IOException {
        byte[] data = sampleMp4(VideoService.CHUNK_SIZE_BYTES * 2 + 123);
        Path videoFile = tempDir.resolve("gift.mp4");
        Files.write(videoFile, data);

        FakeTransport transport = new FakeTransport()
                .on(MessageType.VIDEO_START, req -> Response.ok(req.getType(), req.getRequestId(), "upload-99"))
                .on(MessageType.VIDEO_FINISH, req -> Response.ok(req.getType(), req.getRequestId(), Integer.valueOf(77)));
        VideoService service = new VideoService(transport);

        List<Double> progressValues = new ArrayList<>();
        int videoId = service.uploadVideo(15, videoFile, progressValues::add);

        assertEquals(77, videoId);
        List<Request> startRequests = transport.sent(MessageType.VIDEO_START);
        assertEquals(1, startRequests.size());
        StartVideoRequest startPayload = (StartVideoRequest) startRequests.get(0).getPayload();
        assertEquals(15, startPayload.getWishItemId());
        assertEquals(data.length, startPayload.getExpectedSizeBytes());

        List<Request> chunkRequests = transport.sent(MessageType.VIDEO_CHUNK);
        assertEquals(3, chunkRequests.size());
        ByteArrayOutputStream reassembled = new ByteArrayOutputStream();
        for (int i = 0; i < chunkRequests.size(); i++) {
            VideoChunkRequest chunkPayload = (VideoChunkRequest) chunkRequests.get(i).getPayload();
            assertEquals("upload-99", chunkPayload.getUploadId());
            assertEquals(i, chunkPayload.getChunkIndex());
            reassembled.write(chunkPayload.getData());
        }
        assertEquals(VideoService.CHUNK_SIZE_BYTES, ((VideoChunkRequest) chunkRequests.get(0).getPayload()).getData().length);
        assertEquals(VideoService.CHUNK_SIZE_BYTES, ((VideoChunkRequest) chunkRequests.get(1).getPayload()).getData().length);
        assertEquals(123, ((VideoChunkRequest) chunkRequests.get(2).getPayload()).getData().length);
        assertArrayEquals(data, reassembled.toByteArray());

        List<Request> finishRequests = transport.sent(MessageType.VIDEO_FINISH);
        assertEquals(1, finishRequests.size());
        assertEquals("upload-99", ((FinishVideoRequest) finishRequests.get(0).getPayload()).getUploadId());

        assertEquals(3, progressValues.size());
        assertEquals(1.0, progressValues.get(2), 0.0001);
    }

    @Test
    void uploadVideo_invalidFile_doesNotContactServer() throws IOException {
        Path badFile = tempDir.resolve("bad.txt");
        Files.writeString(badFile, "not a video");
        FakeTransport transport = new FakeTransport();
        VideoService service = new VideoService(transport);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.uploadVideo(1, badFile, null));

        assertEquals(ErrorCode.VALIDATION_FAILED, ex.getErrorCode());
        assertTrue(transport.sent.isEmpty());
    }

    @Test
    void uploadVideo_itemNotFunded_throwsFriendlyMessage() throws IOException {
        Path videoFile = tempDir.resolve("gift.mp4");
        Files.write(videoFile, sampleMp4(32));
        FakeTransport transport = new FakeTransport()
                .on(MessageType.VIDEO_START, req ->
                        Response.error(req.getType(), req.getRequestId(), ErrorCode.ITEM_NOT_FUNDED, "not funded"));
        VideoService service = new VideoService(transport);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.uploadVideo(1, videoFile, null));

        assertEquals(ErrorCode.ITEM_NOT_FUNDED, ex.getErrorCode());
        assertEquals(VideoService.MSG_ITEM_NOT_FUNDED, ex.getMessage());
    }

    @Test
    void downloadVideo_reassemblesAllChunksToFile() throws IOException {
        byte[] part0 = new byte[]{1, 2, 3, 4};
        byte[] part1 = new byte[]{5, 6, 7};
        FakeTransport transport = new FakeTransport()
                .on(MessageType.VIDEO_DOWNLOAD, req -> {
                    DownloadVideoRequest payload = (DownloadVideoRequest) req.getPayload();
                    assertEquals(15, payload.getWishItemId());
                    byte[] bytes = payload.getChunkIndex() == 0 ? part0 : part1;
                    return Response.ok(req.getType(), req.getRequestId(),
                            new VideoChunkData(77, 7, payload.getChunkIndex(), 2, bytes));
                });
        VideoService service = new VideoService(transport);

        Path output = tempDir.resolve("downloaded.mp4");
        List<Double> progressValues = new ArrayList<>();
        Path saved = service.downloadVideo(15, output, progressValues::add);

        assertEquals(output, saved);
        assertArrayEquals(new byte[]{1, 2, 3, 4, 5, 6, 7}, Files.readAllBytes(saved));
        assertEquals(List.of(0.5, 1.0), progressValues);
    }

    @Test
    void downloadVideo_missingVideo_throwsNotFoundMessage() {
        FakeTransport transport = new FakeTransport()
                .on(MessageType.VIDEO_DOWNLOAD, req ->
                        Response.error(req.getType(), req.getRequestId(), ErrorCode.NOT_FOUND, "missing"));
        VideoService service = new VideoService(transport);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.downloadVideo(15, tempDir.resolve("out.mp4"), null));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
        assertEquals(VideoService.MSG_NOT_FOUND, ex.getMessage());
    }

    @Test
    void uploadAndDownload_withCompletionTarget_setsByCompletionIdFlag() throws IOException {
        byte[] data = sampleMp4(64);
        Path videoFile = tempDir.resolve("completion.mp4");
        Files.write(videoFile, data);

        FakeTransport transport = new FakeTransport()
                .on(MessageType.VIDEO_START, req -> Response.ok(req.getType(), req.getRequestId(), "upload-c"))
                .on(MessageType.VIDEO_FINISH, req -> Response.ok(req.getType(), req.getRequestId(), Integer.valueOf(88)))
                .on(MessageType.VIDEO_DOWNLOAD, req -> Response.ok(req.getType(), req.getRequestId(),
                        new VideoChunkData(88, data.length, 0, 1, data)));
        VideoService service = new VideoService(transport);

        VideoScreenArgs args = VideoScreenArgs.forCompletion(12, "Gift");
        int videoId = service.uploadVideo(args, videoFile, null);
        Path out = service.downloadVideo(args, tempDir.resolve("dl.mp4"), null);

        assertEquals(88, videoId);
        assertArrayEquals(data, Files.readAllBytes(out));
        StartVideoRequest startReq = (StartVideoRequest) transport.sent(MessageType.VIDEO_START).get(0).getPayload();
        DownloadVideoRequest dlReq = (DownloadVideoRequest) transport.sent(MessageType.VIDEO_DOWNLOAD).get(0).getPayload();
        assertTrue(startReq.isByCompletionId());
        assertEquals(12, startReq.getWishItemId());
        assertTrue(dlReq.isByCompletionId());
        assertEquals(12, dlReq.getWishItemId());
    }

    private static byte[] sampleMp4(int length) {
        byte[] data = new byte[length];
        data[4] = 'f';
        data[5] = 't';
        data[6] = 'y';
        data[7] = 'p';
        for (int i = 8; i < length; i++) {
            data[i] = (byte) (i % 127);
        }
        return data;
    }
}
