package iwish.server.features.video.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UploadSessionTest {
    @Test
    void rejectsNonPositiveOrOversizedVideo() {
        assertThrows(IllegalArgumentException.class, () -> new UploadSession("u1", 1, 2, 0));
        assertThrows(IllegalArgumentException.class, () -> new UploadSession("u1", 1, 2, -5));
        assertThrows(
                IllegalArgumentException.class,
                () -> new UploadSession("u1", 1, 2, UploadSession.MAX_BYTES + 1));
    }

    @Test
    void acceptsSequentialChunksUntilExactExpectedSize() {
        UploadSession session = new UploadSession("u1", 10, 20, 100);
        assertFalse(session.isComplete());

        session.acceptedChunk(0, new byte[60]);
        assertFalse(session.isComplete());

        session.acceptedChunk(1, new byte[40]);
        assertTrue(session.isComplete());
        assertEquals("u1", session.getUploadId());
        assertEquals(10, session.getWishItemId());
        assertEquals(20, session.getUploaderId());
        assertEquals(100, session.getExpectedSizeBytes());
    }

    @Test
    void rejectsOutOfOrderChunkInvalidLengthAndSizeOverflow() {
        UploadSession session = new UploadSession("u2", 1, 2, 100);
        assertThrows(IllegalStateException.class, () -> session.acceptedChunk(1, new byte[10]));
        assertThrows(IllegalArgumentException.class, () -> session.acceptedChunk(0, null));
        assertThrows(IllegalArgumentException.class, () -> session.acceptedChunk(0, new byte[0]));
        assertThrows(
                IllegalArgumentException.class,
                () -> session.acceptedChunk(0, new byte[UploadSession.CHUNK_BYTES + 1]));

        session.acceptedChunk(0, new byte[80]);
        assertThrows(IllegalStateException.class, () -> session.acceptedChunk(1, new byte[21]));
    }
}
