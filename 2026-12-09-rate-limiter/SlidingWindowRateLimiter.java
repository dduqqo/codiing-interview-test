import java.util.*;

/**
 * 슬라이딩 윈도우 Rate Limiter (단일 스레드 버전)
 *
 * - 사용자별로 허용된 요청 시각을 Deque에 시간순으로 저장
 * - timestamp - 1000 < t <= timestamp 인 기록만 센다
 * - 거절된 요청은 기록하지 않는다
 *
 * 시간: 호출당 최악 O(N), 분할상환 O(1) / 공간: O(M * N)
 */
public class SlidingWindowRateLimiter implements RateLimiter {

    private static final long WINDOW_MS = 1000;

    private final int limit;
    private final Map<String, Deque<Long>> requests = new HashMap<>();

    public SlidingWindowRateLimiter(int limit) {
        this.limit = limit;
    }

    @Override
    public boolean allow(String userId, long timestamp) {
        // 없으면 빈 큐를 만들어 맵에 저장하고 반환 (getOrDefault는 저장하지 않으므로 X)
        Deque<Long> q = requests.computeIfAbsent(userId, k -> new ArrayDeque<>());

        // 윈도우 밖의 오래된 기록 제거 (경계값 포함해서 제거)
        while (!q.isEmpty() && q.peekFirst() <= timestamp - WINDOW_MS) {
            q.pollFirst();
        }

        if (q.size() < limit) {
            q.addLast(timestamp);
            return true;
        }
        return false;
    }
}
