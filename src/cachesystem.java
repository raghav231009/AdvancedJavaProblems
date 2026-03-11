import java.util.*;

/**
 * Multi-Level Cache System
 * L1: Memory Cache (10,000 videos) - LinkedHashMap with LRU
 * L2: SSD Cache (100,000 videos) - HashMap simulation
 * L3: Database - Full storage
 */

class VideoData {
    String videoId;
    String content;

    public VideoData(String videoId, String content) {
        this.videoId = videoId;
        this.content = content;
    }
}

class LRUCache<K,V> extends LinkedHashMap<K,V> {

    private int capacity;

    public LRUCache(int capacity) {
        super(capacity,0.75f,true); // access-order
        this.capacity = capacity;
    }

    protected boolean removeEldestEntry(Map.Entry<K,V> eldest) {
        return size() > capacity;
    }
}

class MultiLevelCache {

    // L1 Memory Cache
    private LRUCache<String, VideoData> L1;

    // L2 SSD Cache (simulated)
    private Map<String, VideoData> L2;

    // L3 Database
    private Map<String, VideoData> L3;

    // Access tracking
    private Map<String,Integer> accessCount;

    // Statistics
    private int L1Hits = 0;
    private int L2Hits = 0;
    private int L3Hits = 0;
    private int totalRequests = 0;

    private final int L1_CAPACITY = 10000;
    private final int L2_CAPACITY = 100000;

    // Promotion threshold
    private final int PROMOTION_THRESHOLD = 5;

    public MultiLevelCache() {

        L1 = new LRUCache<>(L1_CAPACITY);
        L2 = new HashMap<>();
        L3 = new HashMap<>();
        accessCount = new HashMap<>();

        // preload database
        for(int i=1;i<=200000;i++){
            String id = "video_"+i;
            L3.put(id,new VideoData(id,"VideoContent"+i));
        }
    }

    public VideoData getVideo(String videoId){

        totalRequests++;

        long start = System.currentTimeMillis();

        // ---------- L1 CACHE ----------
        if(L1.containsKey(videoId)){
            L1Hits++;
            System.out.println("L1 Cache HIT (0.5ms)");
            return L1.get(videoId);
        }

        System.out.println("L1 Cache MISS");

        // ---------- L2 CACHE ----------
        if(L2.containsKey(videoId)){
            L2Hits++;
            System.out.println("L2 Cache HIT (5ms)");

            VideoData video = L2.get(videoId);

            incrementAccess(videoId);

            if(accessCount.get(videoId) > PROMOTION_THRESHOLD){
                promoteToL1(videoId,video);
                System.out.println("Promoted to L1");
            }

            return video;
        }

        System.out.println("L2 Cache MISS");

        // ---------- L3 DATABASE ----------
        if(L3.containsKey(videoId)){
            L3Hits++;
            System.out.println("L3 Database HIT (150ms)");

            VideoData video = L3.get(videoId);

            addToL2(videoId,video);

            incrementAccess(videoId);

            return video;
        }

        System.out.println("Video not found");

        return null;
    }

    private void incrementAccess(String videoId){
        accessCount.put(videoId,accessCount.getOrDefault(videoId,0)+1);
    }

    private void promoteToL1(String videoId,VideoData video){

        if(L1.size() >= L1_CAPACITY){
            Iterator<String> it = L1.keySet().iterator();
            it.next();
            it.remove();
        }

        L1.put(videoId,video);
    }

    private void addToL2(String videoId,VideoData video){

        if(L2.size() >= L2_CAPACITY){

            Iterator<String> it = L2.keySet().iterator();
            if(it.hasNext()){
                it.next();
                it.remove();
            }
        }

        L2.put(videoId,video);
    }

    // Cache invalidation when content updates
    public void invalidateVideo(String videoId){

        L1.remove(videoId);
        L2.remove(videoId);
        L3.remove(videoId);

        System.out.println("Video "+videoId+" invalidated from cache");
    }

    public void getStatistics(){

        double L1Rate = (double)L1Hits/totalRequests *100;
        double L2Rate = (double)L2Hits/totalRequests *100;
        double L3Rate = (double)L3Hits/totalRequests *100;

        System.out.println("\n========= Cache Statistics =========");

        System.out.println("L1 Hit Rate: "+String.format("%.2f",L1Rate)+"%");
        System.out.println("L2 Hit Rate: "+String.format("%.2f",L2Rate)+"%");
        System.out.println("L3 Hit Rate: "+String.format("%.2f",L3Rate)+"%");

        double overall = ((double)(L1Hits+L2Hits)/totalRequests)*100;

        System.out.println("Overall Hit Rate: "+String.format("%.2f",overall)+"%");
    }
}


public class cachesystem {

    public static void main(String[] args) {

        MultiLevelCache cache = new MultiLevelCache();

        System.out.println("Request: video_123");

        cache.getVideo("video_123");

        System.out.println("\nSecond request:");

        cache.getVideo("video_123");

        System.out.println("\nAnother request:");

        cache.getVideo("video_999");

        cache.getStatistics();

        System.out.println("\nInvalidating video_123");

        cache.invalidateVideo("video_123");
    }
}