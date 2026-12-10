package iwish.server.features.video.domain;



public class UploadSession {
    public static final int MAX_BYTES = 20 * 1024 * 1024;
    public static final int CHUNK_BYTES = 64 * 1024;

    private final String uploadId;
    private final int wishItemId;
    private final int uploaderId;
    private final int expectedSizeBytes;
    private int nextChunkIndex = 0;
    private int receivedBytes = 0;

    public UploadSession(String uploadId, int wishItemId, int uploaderId, int expectedSizeBytes){
        if (expectedSizeBytes <= 0 || expectedSizeBytes > MAX_BYTES){
            throw new IllegalArgumentException("Video size must be between 1 byte and 20MB");
        }
        this.uploadId = uploadId;
        this.uploaderId = uploaderId;
        this.wishItemId = wishItemId;
        this.expectedSizeBytes = expectedSizeBytes;
    }
    public synchronized void acceptedChunk(int chunkIndex, byte[] data){
        
        if(chunkIndex != nextChunkIndex){
            throw new IllegalStateException("Ecpected Chunk: " + nextChunkIndex + "but got Chunk: " + chunkIndex);
        }
        
        if(data == null || data.length == 0 || data.length > CHUNK_BYTES){
            throw new IllegalArgumentException("Invalid chunk length!");
        
        }
        if(receivedBytes + data.length > expectedSizeBytes){
            throw new IllegalStateException("Upload exceeded expected size!");
        }
        receivedBytes += data.length;
        nextChunkIndex++;
    }
    public synchronized boolean isComplete(){
        return receivedBytes == expectedSizeBytes;
    }
    public String getUploadId(){
        return uploadId;
    }
    public int getWishItemId(){
        return wishItemId;
    }
    public int getUploaderId(){
        return uploaderId;
    }
    public  int getExpectedSizeBytes(){
        return expectedSizeBytes;
    }
}