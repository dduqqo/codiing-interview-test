import java.util.*;

public class SlidingWindowRateLimiter implements RateLimiter {

    private final int limit;
    private final Map<String, Deque<Long>> requests = new HashMap<>();

    public SlidingWindowRateLimiter(int limit) {
        this.limit = limit;
    }

    @Override
    public boolean allow(String userId, long timestamp) {
        Deque<Long> q = requests.computeIfAbsent(userId, k -> new ArrayDeque<>());
        long validTime = timestamp - 1000;
        
        while(!q.isEmtpy()){
            if(q.peek() > validTime) {
                break;
            }    
            q.poll();
        }
        
        if(q.size() < limit) {
            q.offer(timestamp);
            requests.put(userId q);
            return true
        }
        
        return false;
    }
}
