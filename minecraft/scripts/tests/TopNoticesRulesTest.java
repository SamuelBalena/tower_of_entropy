import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Headless unit test for TopNotices single-queue priority rules: LEVEL_UP > TITLE > REGION. */
public final class TopNoticesRulesTest {
    enum Kind { LEVEL_UP, TITLE, REGION }
    record Notice(Kind kind, String id, int duration) {}

    static final class QueueModel {
        private final ArrayDeque<Notice> level = new ArrayDeque<>();
        private final ArrayDeque<Notice> title = new ArrayDeque<>();
        private final ArrayDeque<Notice> region = new ArrayDeque<>();
        Notice active;
        int remaining;

        void enqueue(Notice n) {
            ArrayDeque<Notice> q = switch (n.kind) {
                case LEVEL_UP -> level;
                case TITLE -> title;
                case REGION -> region;
            };
            if (q.size() < 40) q.add(n);
        }

        void tick() {
            if (remaining > 0) {
                remaining--;
                if (remaining == 0) active = null;
            }
            if (active == null) {
                Notice next = !level.isEmpty() ? level.poll()
                        : !title.isEmpty() ? title.poll()
                        : region.poll();
                if (next != null) {
                    active = next;
                    remaining = next.duration;
                }
            }
        }

        void clear() {
            level.clear();
            title.clear();
            region.clear();
            active = null;
            remaining = 0;
        }
    }

    private static int checks;
    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        QueueModel q = new QueueModel();

        // Enqueue in reverse priority order: REGION, TITLE, LEVEL_UP
        q.enqueue(new Notice(Kind.REGION, "silver_forest", 2));
        q.enqueue(new Notice(Kind.TITLE, "hunter", 2));
        q.enqueue(new Notice(Kind.LEVEL_UP, "lv2", 2));

        // Tick 1: only LEVEL_UP should activate
        q.tick();
        check(q.active != null && q.active.kind == Kind.LEVEL_UP, "LEVEL_UP must show first");
        check(q.remaining == 2, "LEVEL_UP duration must be 2");

        // Tick 2: still LEVEL_UP (only 1 at a time)
        q.tick();
        check(q.active != null && q.active.kind == Kind.LEVEL_UP && q.remaining == 1, "only 1 notice active");

        // Tick 3: LEVEL_UP expires -> TITLE takes over immediately
        q.tick();
        check(q.active != null && q.active.kind == Kind.TITLE, "TITLE must show after LEVEL_UP");

        // Tick 4: still TITLE
        q.tick();
        check(q.active != null && q.active.kind == Kind.TITLE && q.remaining == 1, "TITLE remains active");

        // Tick 5: TITLE expires -> REGION takes over
        q.tick();
        check(q.active != null && q.active.kind == Kind.REGION, "REGION must show after TITLE");

        // Tick 6-7: REGION expires -> idle
        q.tick();
        q.tick();
        check(q.active == null && q.remaining == 0, "queue must become idle after all expire");

        // Order preservation within same kind
        List<String> shown = new ArrayList<>();
        q.enqueue(new Notice(Kind.REGION, "r1", 1));
        q.enqueue(new Notice(Kind.REGION, "r2", 1));
        for (int i = 0; i < 3; i++) {
            q.tick();
            if (q.active != null) shown.add(q.active.id);
        }
        check(shown.equals(List.of("r1", "r2")), "FIFO order within same priority: " + shown);

        // Logout clear
        q.enqueue(new Notice(Kind.LEVEL_UP, "lv3", 5));
        q.tick();
        q.clear();
        check(q.active == null && q.remaining == 0, "clear must reset active notice");

        System.out.println("PASS: " + checks + " TopNotices priority/queue checks");
    }
}
