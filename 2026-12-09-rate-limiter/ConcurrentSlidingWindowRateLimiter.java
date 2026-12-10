import java.util.*;
import java.util.concurrent.*;

/**
 * [참고 구현] 꼬리 질문 후 참고한 모범 구현입니다. 직접 작성한 코드가 아닙니다.
 * 직접 다시 작성하면 이 파일을 교체할 예정입니다.
 *
 * 슬라이딩 윈도우 Rate Limiter (멀티스레드 + 메모리 정리 버전)
 *
 * 꼬리 질문 반영
 * - Q1 동시성: ConcurrentHashMap.compute로 키 단위 원자적 처리
 *   (조회 → 오래된 기록 삭제 → 개수 확인 → 추가 → 저장이 한 번에 실행됨)
 * - Q2 메모리: 주기적으로 마지막 요청이 윈도우 밖인 사용자의 엔트리를 삭제
 *   (computeIfPresent에서 null을 반환하면 엔트리가 원자적으로 제거됨)
 *
 * 주의: 큐는 반드시 compute 계열 람다 안에서만 다룬다.
 *      get()은 락 없이 읽기 때문에 바깥에서 큐를 만지면 레이스가 생긴다.
 */
public class ConcurrentSlidingWindowRateLimiter implements RateLimiter {

    private static final long WINDOW_MS = 1000;

    private final int limit;
    private final ConcurrentHashMap<String, Deque<Long>> requests = new ConcurrentHashMap<>();

    public ConcurrentSlidingWindowRateLimiter(int limit) {
        this.limit = limit;
    }

    @Override
    public boolean allow(String userId, long timestamp) {
        boolean[] allowed = new boolean[1]; // 람다 안에서 결과를 꺼내기 위한 용도

        requests.compute(userId, (k, q) -> {
            if (q == null) {
                q = new ArrayDeque<>();
            }
            while (!q.isEmpty() && q.peekFirst() <= timestamp - WINDOW_MS) {
                q.pollFirst();
            }
            if (q.size() < limit) {
                q.addLast(timestamp);
                allowed[0] = true;
            }
            return q;
        });

        return allowed[0];
    }

    /**
     * ScheduledExecutorService 등으로 주기적으로 호출한다.
     * 마지막(가장 최근) 요청조차 윈도우 밖이면 큐 전체가 쓸모없으므로 엔트리 삭제.
     */
    public void cleanUp(long now) {
        for (String userId : requests.keySet()) {
            requests.computeIfPresent(userId, (k, q) ->
                q.isEmpty() || q.peekLast() <= now - WINDOW_MS ? null : q);
        }
    }
}
