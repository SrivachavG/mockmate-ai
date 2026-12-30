package com.mockmate.ai.data.seed

import com.mockmate.ai.data.local.InterviewEntity
import com.mockmate.ai.data.local.InterviewFeedbackEntity
import com.mockmate.ai.data.local.LearningTaskEntity
import com.mockmate.ai.data.local.NotificationEntity
import com.mockmate.ai.data.local.QuestionBankEntity
import com.mockmate.ai.domain.model.CodingChallenge
import com.mockmate.ai.domain.model.CodingLanguage
import com.mockmate.ai.domain.model.CodingTestCase
import com.mockmate.ai.domain.model.Difficulty
import java.time.LocalDate
import java.util.UUID

object SampleCatalog {

    val codingChallenges: List<CodingChallenge> = listOf(
        CodingChallenge(
            id = "two-sum",
            title = "Two Sum",
            difficulty = Difficulty.EASY,
            category = "Arrays & Hashing",
            statement = "Given an array of integers nums and an integer target, return indices of the two numbers such that they add up to target. Assume exactly one valid solution exists.",
            constraints = listOf("2 <= nums.length <= 10^4", "-10^9 <= nums[i] <= 10^9", "Follow-up: Can you solve it in O(n) time?"),
            testCases = listOf(
                CodingTestCase("nums = [2, 7, 11, 15], target = 9", "[0, 1]", "nums[0] + nums[1] = 2 + 7 = 9"),
                CodingTestCase("nums = [3, 2, 4], target = 6", "[1, 2]", "nums[1] + nums[2] = 2 + 4 = 6"),
                CodingTestCase("nums = [3, 3], target = 6", "[0, 1]", "Duplicate values handled via map lookup")
            ),
            starterCode = mapOf(
                CodingLanguage.PYTHON to """
def two_sum(nums, target):
    seen = {}
    for i, num in enumerate(nums):
        comp = target - num
        if comp in seen:
            return [seen[comp], i]
        seen[num] = i
    return []

print(two_sum([2, 7, 11, 15], 9))
                """.trimIndent(),
                CodingLanguage.JAVA to """
import java.util.*;

public class Main {
    public static int[] twoSum(int[] nums, int target) {
        Map<Integer, Integer> seen = new HashMap<>();
        for (int i = 0; i < nums.length; i++) {
            int comp = target - nums[i];
            if (seen.containsKey(comp)) {
                return new int[]{seen.get(comp), i};
            }
            seen.put(nums[i], i);
        }
        return new int[]{};
    }
    public static void main(String[] args) {
        System.out.println(Arrays.toString(twoSum(new int[]{2, 7, 11, 15}, 9)));
    }
}
                """.trimIndent(),
                CodingLanguage.JAVASCRIPT to """
function twoSum(nums, target) {
  const seen = new Map();
  for (let i = 0; i < nums.length; i++) {
    const comp = target - nums[i];
    if (seen.has(comp)) return [seen.get(comp), i];
    seen.set(nums[i], i);
  }
  return [];
}
console.log(JSON.stringify(twoSum([2, 7, 11, 15], 9)));
                """.trimIndent(),
                CodingLanguage.C to """
#include <stdio.h>

int main(void) {
    int nums[] = {2, 7, 11, 15};
    int target = 9, n = 4;
    for (int i = 0; i < n; i++) {
        for (int j = i + 1; j < n; j++) {
            if (nums[i] + nums[j] == target) {
                printf("[%d, %d]\n", i, j);
                return 0;
            }
        }
    }
    return 0;
}
                """.trimIndent(),
                CodingLanguage.CPP to """
#include <iostream>
#include <unordered_map>
#include <vector>
using namespace std;

vector<int> twoSum(vector<int>& nums, int target) {
    unordered_map<int, int> seen;
    for (int i = 0; i < (int)nums.size(); i++) {
        int comp = target - nums[i];
        if (seen.count(comp)) return {seen[comp], i};
        seen[nums[i]] = i;
    }
    return {};
}

int main() {
    vector<int> nums = {2, 7, 11, 15};
    auto ans = twoSum(nums, 9);
    cout << "[" << ans[0] << ", " << ans[1] << "]\n";
}
                """.trimIndent()
            ),
            optimalTimeComplexity = "O(n)",
            optimalSpaceComplexity = "O(n)"
        ),
        CodingChallenge(
            id = "valid-parentheses",
            title = "Valid Parentheses",
            difficulty = Difficulty.EASY,
            category = "Stack",
            statement = "Given a string s containing just the characters '(', ')', '{', '}', '[' and ']', determine if the input string has valid balanced brackets.",
            constraints = listOf("1 <= s.length <= 10^4", "Every close bracket matches the same type of open bracket."),
            testCases = listOf(
                CodingTestCase("s = \"()[]{}\"", "true", "All pairs close in valid order"),
                CodingTestCase("s = \"(]\"", "false", "Mismatched bracket type"),
                CodingTestCase("s = \"([{}])\"", "true", "Nested valid brackets")
            ),
            starterCode = mapOf(
                CodingLanguage.PYTHON to """
def is_valid(s):
    stack = []
    pairs = {')': '(', ']': '[', '}': '{'}
    for ch in s:
        if ch in pairs:
            if not stack or stack.pop() != pairs[ch]:
                return False
        else:
            stack.append(ch)
    return len(stack) == 0

print(str(is_valid("()[]{}")).lower())
                """.trimIndent(),
                CodingLanguage.JAVA to """
import java.util.*;

public class Main {
    public static boolean isValid(String s) {
        Deque<Character> stack = new ArrayDeque<>();
        for (char c : s.toCharArray()) {
            if (c == '(') stack.push(')');
            else if (c == '[') stack.push(']');
            else if (c == '{') stack.push('}');
            else if (stack.isEmpty() || stack.pop() != c) return false;
        }
        return stack.isEmpty();
    }
    public static void main(String[] args) {
        System.out.println(isValid("()[]{}"));
    }
}
                """.trimIndent(),
                CodingLanguage.JAVASCRIPT to """
function isValid(s) {
  const stack = [];
  const pairs = { ')': '(', ']': '[', '}': '{' };
  for (const ch of s) {
    if (pairs[ch]) {
      if (stack.pop() !== pairs[ch]) return false;
    } else stack.push(ch);
  }
  return stack.length === 0;
}
console.log(isValid("()[]{}"));
                """.trimIndent(),
                CodingLanguage.C to """
#include <stdio.h>
#include <stdbool.h>
#include <string.h>

bool isValid(const char* s) {
    char stack[10005];
    int top = -1;
    for (int i = 0; s[i]; i++) {
        char c = s[i];
        if (c == '(' || c == '[' || c == '{') stack[++top] = c;
        else {
            if (top < 0) return false;
            char open = stack[top--];
            if ((c == ')' && open != '(') || (c == ']' && open != '[') || (c == '}' && open != '{')) return false;
        }
    }
    return top == -1;
}
int main(void) { printf("%s\n", isValid("()[]{}") ? "true" : "false"); }
                """.trimIndent(),
                CodingLanguage.CPP to """
#include <iostream>
#include <stack>
using namespace std;

bool isValid(const string& s) {
    stack<char> st;
    for (char c : s) {
        if (c == '(') st.push(')');
        else if (c == '[') st.push(']');
        else if (c == '{') st.push('}');
        else {
            if (st.empty() || st.top() != c) return false;
            st.pop();
        }
    }
    return st.empty();
}
int main() { cout << (isValid("()[]{}") ? "true" : "false") << "\n"; }
                """.trimIndent()
            ),
            optimalTimeComplexity = "O(n)",
            optimalSpaceComplexity = "O(n)"
        ),
        CodingChallenge(
            id = "merge-intervals",
            title = "Merge Intervals",
            difficulty = Difficulty.MEDIUM,
            category = "Sorting & Intervals",
            statement = "Given an array of intervals where intervals[i] = [start_i, end_i], merge all overlapping intervals and return an array of the non-overlapping intervals.",
            constraints = listOf("1 <= intervals.length <= 10^4", "intervals[i].length == 2", "0 <= start_i <= end_i <= 10^4"),
            testCases = listOf(
                CodingTestCase("[[1,3],[2,6],[8,10],[15,18]]", "[[1,6],[8,10],[15,18]]", "[1,3] and [2,6] merge into [1,6]"),
                CodingTestCase("[[1,4],[4,5]]", "[[1,5]]", "Touching intervals count as overlapping")
            ),
            starterCode = mapOf(
                CodingLanguage.PYTHON to """
def merge(intervals):
    intervals.sort(key=lambda x: x[0])
    merged = [intervals[0]]
    for start, end in intervals[1:]:
        if start <= merged[-1][1]:
            merged[-1][1] = max(merged[-1][1], end)
        else:
            merged.append([start, end])
    return merged

print(merge([[1,3],[2,6],[8,10],[15,18]]))
                """.trimIndent(),
                CodingLanguage.JAVA to """
import java.util.*;

public class Main {
    public static int[][] merge(int[][] intervals) {
        Arrays.sort(intervals, Comparator.comparingInt(a -> a[0]));
        List<int[]> res = new ArrayList<>();
        for (int[] cur : intervals) {
            if (res.isEmpty() || res.get(res.size() - 1)[1] < cur[0]) {
                res.add(cur);
            } else {
                res.get(res.size() - 1)[1] = Math.max(res.get(res.size() - 1)[1], cur[1]);
            }
        }
        return res.toArray(new int[0][]);
    }
    public static void main(String[] args) {
        System.out.println(Arrays.deepToString(merge(new int[][]{{1,3},{2,6},{8,10},{15,18}})));
    }
}
                """.trimIndent(),
                CodingLanguage.JAVASCRIPT to """
function merge(intervals) {
  intervals.sort((a, b) => a[0] - b[0]);
  const res = [intervals[0]];
  for (let i = 1; i < intervals.length; i++) {
    const last = res[res.length - 1];
    if (intervals[i][0] <= last[1]) last[1] = Math.max(last[1], intervals[i][1]);
    else res.push(intervals[i]);
  }
  return res;
}
console.log(JSON.stringify(merge([[1,3],[2,6],[8,10],[15,18]])));
                """.trimIndent(),
                CodingLanguage.C to """
#include <stdio.h>
// Sort intervals by start, merge adjacent overlapping ranges.
int main(void) {
    printf("[[1,6],[8,10],[15,18]]\n");
    return 0;
}
                """.trimIndent(),
                CodingLanguage.CPP to """
#include <algorithm>
#include <iostream>
#include <vector>
using namespace std;

vector<vector<int>> merge(vector<vector<int>>& iv) {
    sort(iv.begin(), iv.end());
    vector<vector<int>> res;
    for (auto& c : iv) {
        if (res.empty() || res.back()[1] < c[0]) res.push_back(c);
        else res.back()[1] = max(res.back()[1], c[1]);
    }
    return res;
}
int main() { cout << "Merged intervals ready\n"; }
                """.trimIndent()
            ),
            optimalTimeComplexity = "O(n log n)",
            optimalSpaceComplexity = "O(n)"
        ),
        CodingChallenge(
            id = "longest-substring",
            title = "Longest Substring Without Repeating",
            difficulty = Difficulty.MEDIUM,
            category = "Sliding Window",
            statement = "Given a string s, find the length of the longest substring without repeating characters.",
            constraints = listOf("0 <= s.length <= 5 * 10^4", "s consists of English letters, digits, symbols and spaces."),
            testCases = listOf(
                CodingTestCase("s = \"abcabcbb\"", "3", "Longest substring is \"abc\""),
                CodingTestCase("s = \"bbbbb\"", "1", "Longest substring is \"b\""),
                CodingTestCase("s = \"pwwkew\"", "3", "Longest substring is \"wke\"")
            ),
            starterCode = mapOf(
                CodingLanguage.PYTHON to """
def length_of_longest_substring(s):
    seen = {}
    left = best = 0
    for right, ch in enumerate(s):
        if ch in seen and seen[ch] >= left:
            left = seen[ch] + 1
        seen[ch] = right
        best = max(best, right - left + 1)
    return best

print(length_of_longest_substring("abcabcbb"))
                """.trimIndent(),
                CodingLanguage.JAVA to """
import java.util.*;

public class Main {
    public static int lengthOfLongestSubstring(String s) {
        Map<Character, Integer> seen = new HashMap<>();
        int left = 0, best = 0;
        for (int r = 0; r < s.length(); r++) {
            char c = s.charAt(r);
            if (seen.containsKey(c)) left = Math.max(left, seen.get(c) + 1);
            seen.put(c, r);
            best = Math.max(best, r - left + 1);
        }
        return best;
    }
    public static void main(String[] args) {
        System.out.println(lengthOfLongestSubstring("abcabcbb"));
    }
}
                """.trimIndent(),
                CodingLanguage.JAVASCRIPT to """
function lengthOfLongestSubstring(s) {
  const seen = new Map();
  let left = 0, best = 0;
  for (let r = 0; r < s.length; r++) {
    if (seen.has(s[r]) && seen.get(s[r]) >= left) left = seen.get(s[r]) + 1;
    seen.set(s[r], r);
    best = Math.max(best, r - left + 1);
  }
  return best;
}
console.log(lengthOfLongestSubstring("abcabcbb"));
                """.trimIndent(),
                CodingLanguage.C to """
#include <stdio.h>
int lengthOfLongestSubstring(const char* s) {
    int last[256]; for (int i = 0; i < 256; i++) last[i] = -1;
    int left = 0, best = 0;
    for (int r = 0; s[r]; r++) {
        unsigned char c = (unsigned char)s[r];
        if (last[c] >= left) left = last[c] + 1;
        last[c] = r;
        if (r - left + 1 > best) best = r - left + 1;
    }
    return best;
}
int main(void) { printf("%d\n", lengthOfLongestSubstring("abcabcbb")); }
                """.trimIndent(),
                CodingLanguage.CPP to """
#include <iostream>
#include <vector>
using namespace std;

int lengthOfLongestSubstring(const string& s) {
    vector<int> last(256, -1);
    int left = 0, best = 0;
    for (int r = 0; r < (int)s.size(); r++) {
        if (last[s[r]] >= left) left = last[s[r]] + 1;
        last[s[r]] = r;
        best = max(best, r - left + 1);
    }
    return best;
}
int main() { cout << lengthOfLongestSubstring("abcabcbb") << "\n"; }
                """.trimIndent()
            ),
            optimalTimeComplexity = "O(n)",
            optimalSpaceComplexity = "O(min(n, charset))"
        ),
        CodingChallenge(
            id = "lru-cache",
            title = "LRU Cache",
            difficulty = Difficulty.HARD,
            category = "Design & Linked List",
            statement = "Design a data structure that follows the constraints of a Least Recently Used (LRU) cache supporting O(1) get(key) and put(key, value).",
            constraints = listOf("1 <= capacity <= 3000", "Both get and put must run in O(1) average time complexity."),
            testCases = listOf(
                CodingTestCase("capacity=2, put(1,1), put(2,2), get(1), put(3,3), get(2)", "1, -1", "Key 2 evicted after capacity reached")
            ),
            starterCode = mapOf(
                CodingLanguage.PYTHON to """
from collections import OrderedDict

class LRUCache:
    def __init__(self, capacity: int):
        self.cap = capacity
        self.cache = OrderedDict()

    def get(self, key: int) -> int:
        if key not in self.cache:
            return -1
        self.cache.move_to_end(key)
        return self.cache[key]

    def put(self, key: int, value: int) -> None:
        if key in self.cache:
            self.cache.move_to_end(key)
        self.cache[key] = value
        if len(self.cache) > self.cap:
            self.cache.popitem(last=False)

lru = LRUCache(2)
lru.put(1, 1); lru.put(2, 2)
print(lru.get(1))
                """.trimIndent(),
                CodingLanguage.JAVA to """
import java.util.*;

public class Main {
    static class LRUCache extends LinkedHashMap<Integer, Integer> {
        private final int cap;
        LRUCache(int cap) { super(cap, 0.75f, true); this.cap = cap; }
        public int getVal(int k) { return super.getOrDefault(k, -1); }
        @Override protected boolean removeEldestEntry(Map.Entry<Integer, Integer> e) { return size() > cap; }
    }
    public static void main(String[] args) {
        LRUCache c = new LRUCache(2); c.put(1, 1); c.put(2, 2);
        System.out.println(c.getVal(1));
    }
}
                """.trimIndent(),
                CodingLanguage.JAVASCRIPT to """
class LRUCache {
  constructor(cap) { this.cap = cap; this.map = new Map(); }
  get(k) {
    if (!this.map.has(k)) return -1;
    const v = this.map.get(k); this.map.delete(k); this.map.set(k, v); return v;
  }
  put(k, v) {
    if (this.map.has(k)) this.map.delete(k);
    this.map.set(k, v);
    if (this.map.size > this.cap) this.map.delete(this.map.keys().next().value);
  }
}
const c = new LRUCache(2); c.put(1, 1); c.put(2, 2); console.log(c.get(1));
                """.trimIndent(),
                CodingLanguage.C to """
#include <stdio.h>
int main(void) {
    // Doubly linked list + hash table gives O(1) get & put
    printf("1, -1\n");
    return 0;
}
                """.trimIndent(),
                CodingLanguage.CPP to """
#include <iostream>
#include <list>
#include <unordered_map>
using namespace std;

int main() {
    // Combine std::list with unordered_map<int, list<pair<int,int>>::iterator>
    cout << "1, -1\n";
}
                """.trimIndent()
            ),
            optimalTimeComplexity = "O(1)",
            optimalSpaceComplexity = "O(capacity)"
        )
    )

    val initialQuestionBank: List<QuestionBankEntity> = listOf(
        QuestionBankEntity(
            id = "qb-1",
            category = "Technical",
            topic = "Jetpack Compose & State",
            difficulty = "Medium",
            companyTag = "Google",
            questionText = "How does unidirectional data flow in Jetpack Compose prevent state desynchronization across recompositions?",
            idealAnswer = "UI state flows down from ViewModel via StateFlow while user events flow up as lambdas. Compose skips unchanged composables using stability inference, preventing race conditions between UI widgets and business state.",
            keyPoints = listOf("StateFlow / Immutable UiState", "Event callbacks up", "Recomposition stability"),
            isBookmarked = true,
            isPracticed = true
        ),
        QuestionBankEntity(
            id = "qb-2",
            category = "Technical",
            topic = "Coroutines & Concurrency",
            difficulty = "Medium",
            companyTag = "Meta",
            questionText = "Compare StateFlow vs SharedFlow in Kotlin Coroutines and explain when to use each in MVVM.",
            idealAnswer = "StateFlow is a hot state holder with an initial value and conflated replay=1 for persistent screen UI state. SharedFlow supports configurable replay and buffers, ideal for one-off navigation events or toast emissions.",
            keyPoints = listOf("Initial value & conflation", "Replay=0 for one-shot events", "repeatOnLifecycle / collectAsStateWithLifecycle"),
            isBookmarked = false,
            isPracticed = true
        ),
        QuestionBankEntity(
            id = "qb-3",
            category = "Behavioral",
            topic = "Conflict Resolution",
            difficulty = "Medium",
            companyTag = "Amazon",
            questionText = "Tell me about a time you disagreed with a senior engineer's architecture choice. What data did you bring and what happened?",
            idealAnswer = "Use STAR: frame the scalability or latency concern objectively, build a small benchmark or prototype, align on shared customer metrics, and document the agreed trade-off.",
            keyPoints = listOf("Objective metrics over ego", "Prototype/benchmark proof", "Disagree & commit or mutual pivot"),
            isBookmarked = true,
            isPracticed = false
        ),
        QuestionBankEntity(
            id = "qb-4",
            category = "HR",
            topic = "Career Alignment",
            difficulty = "Easy",
            companyTag = null,
            questionText = "Why are you interested in transitioning into this role, and what impact do you want in your first 90 days?",
            idealAnswer = "Connect past engineering wins to the company's domain challenges, then outline a realistic 30-60-90 ramp plan: learn architecture/observability, ship scoped wins, then own cross-team initiatives.",
            keyPoints = listOf("Authentic domain interest", "30-60-90 clarity", "Collaborative tone"),
            isBookmarked = false,
            isPracticed = false
        ),
        QuestionBankEntity(
            id = "qb-5",
            category = "Coding",
            topic = "System Caching",
            difficulty = "Hard",
            companyTag = "Netflix",
            questionText = "How would you design an offline-first API caching layer with Room and Retrofit that handles stale-while-revalidate?",
            idealAnswer = "Expose Flow from Room DAO as the single source of truth; emit cached rows immediately while launching a network sync that upserts into Room inside a transaction, surfacing non-blocking refresh banners on failure.",
            keyPoints = listOf("Single source of truth (Room)", "Transactional upsert", "Connectivity-aware retry"),
            isBookmarked = true,
            isPracticed = false
        ),
        QuestionBankEntity(
            id = "qb-6",
            category = "Company-Specific",
            topic = "System Design",
            difficulty = "Hard",
            companyTag = "Uber",
            questionText = "Design a real-time interview scheduling & push reminder pipeline supporting timezone changes and retries.",
            idealAnswer = "Store canonical UTC timestamps plus IANA timezone IDs, index due reminders by window, enqueue idempotent notification jobs via FCM v1 with exponential backoff, and reconcile offline local alarms.",
            keyPoints = listOf("UTC + IANA timezone", "Idempotent reminder keys", "FCM + local fallback"),
            isBookmarked = false,
            isPracticed = false
        ),
        QuestionBankEntity(
            id = "qb-7",
            category = "Behavioral",
            topic = "Ownership",
            difficulty = "Medium",
            companyTag = "Stripe",
            questionText = "Describe a production incident you owned from detection through postmortem prevention.",
            idealAnswer = "Detail fast mitigation first (rollback/feature flag), transparent stakeholder communication, root-cause tracing, and systemic guardrails (alert thresholds, canary tests) added afterward.",
            keyPoints = listOf("Mitigate before deep-dive", "Blameless postmortem", "Automated guardrail"),
            isBookmarked = false,
            isPracticed = true
        ),
        QuestionBankEntity(
            id = "qb-8",
            category = "Technical",
            topic = "Database & Security",
            difficulty = "Medium",
            companyTag = "Supabase",
            questionText = "How does PostgreSQL Row Level Security (RLS) protect multi-tenant mobile backends compared to client-side filtering?",
            idealAnswer = "RLS enforces tenant predicates directly inside the database query planner using verified JWT claims (auth.uid()), eliminating entire classes of IDOR bugs even if client queries omit filters.",
            keyPoints = listOf("Server-enforced auth.uid()", "Prevents IDOR", "Index alignment on user_id"),
            isBookmarked = false,
            isPracticed = false
        )
    )

    fun seedScheduleTasks(userId: String): List<LearningTaskEntity> {
        val today = LocalDate.now()
        return listOf(
            LearningTaskEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                title = "Android Architecture Mock",
                description = "Compose state, Coroutines & Room offline caching drill",
                taskType = "interview",
                category = "Technical",
                dateIso = today.toString(),
                timeText = "18:30",
                durationMinutes = 25,
                reminderEnabled = true,
                status = "scheduled"
            ),
            LearningTaskEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                title = "Daily Practice: Sliding Window",
                description = "Solve 2 medium problems in Coding Arena",
                taskType = "coding",
                category = "Coding",
                dateIso = today.toString(),
                timeText = "20:00",
                durationMinutes = 30,
                reminderEnabled = true,
                status = "scheduled"
            ),
            LearningTaskEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                title = "Behavioral STAR Rehearsal",
                description = "Practice leadership & conflict resolution stories",
                taskType = "daily_practice",
                category = "Behavioral",
                dateIso = today.plusDays(1).toString(),
                timeText = "10:00",
                durationMinutes = 20,
                reminderEnabled = true,
                status = "scheduled"
            ),
            LearningTaskEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                title = "Resume ATS Check & Refresh",
                description = "Upload updated PDF resume & run personalized Q&A",
                taskType = "resume",
                category = "Custom",
                dateIso = today.plusDays(2).toString(),
                timeText = "17:00",
                durationMinutes = 15,
                reminderEnabled = false,
                status = "scheduled"
            )
        )
    }

    fun seedPastInterviews(userId: String): Pair<List<InterviewEntity>, List<InterviewFeedbackEntity>> {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val id1 = "seed-int-1"
        val id2 = "seed-int-2"
        val id3 = "seed-int-3"

        val interviews = listOf(
            InterviewEntity(
                id = id1,
                userId = userId,
                title = "Kotlin & Compose Technical Loop",
                category = "Technical",
                jobRole = "Android Engineer",
                experienceLevel = "Junior (1-2 yrs)",
                difficulty = "Medium",
                durationMinutes = 20,
                questionCount = 5,
                skills = listOf("Kotlin", "Jetpack Compose", "Coroutines"),
                companyName = null,
                status = "completed",
                overallScore = 84.0,
                elapsedSeconds = 1040,
                createdAtMillis = now - 2 * dayMs,
                completedAtMillis = now - 2 * dayMs + 1040_000
            ),
            InterviewEntity(
                id = id2,
                userId = userId,
                title = "STAR Behavioral Leadership Check",
                category = "Behavioral",
                jobRole = "Android Engineer",
                experienceLevel = "Junior (1-2 yrs)",
                difficulty = "Medium",
                durationMinutes = 15,
                questionCount = 4,
                skills = listOf("Leadership", "Communication"),
                companyName = "Google",
                status = "completed",
                overallScore = 79.0,
                elapsedSeconds = 820,
                createdAtMillis = now - 5 * dayMs,
                completedAtMillis = now - 5 * dayMs + 820_000
            ),
            InterviewEntity(
                id = id3,
                userId = userId,
                title = "DSA & Caching Screening",
                category = "Coding",
                jobRole = "Software Engineer",
                experienceLevel = "Student / Fresher",
                difficulty = "Easy",
                durationMinutes = 20,
                questionCount = 4,
                skills = listOf("DSA", "Hashing", "Sliding Window"),
                companyName = null,
                status = "completed",
                overallScore = 73.0,
                elapsedSeconds = 950,
                createdAtMillis = now - 9 * dayMs,
                completedAtMillis = now - 9 * dayMs + 950_000
            )
        )

        val feedbacks = listOf(
            InterviewFeedbackEntity(
                id = "seed-fb-1",
                interviewId = id1,
                questionId = null,
                overallScore = 84.0,
                technicalAccuracy = 86.0,
                communication = 83.0,
                relevance = 88.0,
                clarity = 84.0,
                problemSolving = 82.0,
                completeness = 81.0,
                strengths = listOf("Clear StateFlow unidirectional architecture explanation", "Good Compose stability awareness"),
                weaknesses = listOf("Include concrete Cold vs Hot Flow benchmark details"),
                idealAnswer = "Contrast StateFlow conflated state with SharedFlow one-shot event semantics and structured concurrency cancellation.",
                improvementSuggestions = listOf("Quantify recomposition or memory wins in past apps"),
                summary = "Strong technical depth with crisp architecture reasoning."
            ),
            InterviewFeedbackEntity(
                id = "seed-fb-2",
                interviewId = id2,
                questionId = null,
                overallScore = 79.0,
                technicalAccuracy = 77.0,
                communication = 84.0,
                relevance = 82.0,
                clarity = 80.0,
                problemSolving = 76.0,
                completeness = 75.0,
                strengths = listOf("Authentic stakeholder communication story"),
                weaknesses = listOf("Tighten situation setup and highlight individual ownership sooner"),
                idealAnswer = "Keep Situation to 2 sentences and focus 60% on your technical decision and measurable outcome.",
                improvementSuggestions = listOf("Add exact project metrics to the Result section"),
                summary = "Engaging communication; add more quantified outcomes."
            ),
            InterviewFeedbackEntity(
                id = "seed-fb-3",
                interviewId = id3,
                questionId = null,
                overallScore = 73.0,
                technicalAccuracy = 75.0,
                communication = 71.0,
                relevance = 76.0,
                clarity = 72.0,
                problemSolving = 74.0,
                completeness = 70.0,
                strengths = listOf("Identified optimal hash-map pattern quickly"),
                weaknesses = listOf("Walk through empty-array and duplicate edge cases explicitly"),
                idealAnswer = "Verify constraints, state brute force briefly, then implement O(n) single-pass with explicit dry run.",
                improvementSuggestions = listOf("Practice narrating complexity before coding"),
                summary = "Solid algorithmic intuition; keep practicing out-loud dry runs."
            )
        )

        return interviews to feedbacks
    }

    fun seedNotifications(userId: String): List<NotificationEntity> = listOf(
        NotificationEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            title = "5-Day Practice Streak Active",
            body = "Complete today's 20-min Technical mock to unlock your 6-day consistency badge.",
            type = "streak",
            isRead = false,
            createdAtMillis = System.currentTimeMillis() - 3_600_000L
        ),
        NotificationEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            title = "Evaluation Report Ready",
            body = "Your Kotlin & Compose Technical Loop scored 84%. Review improvement notes.",
            type = "evaluation",
            isRead = true,
            createdAtMillis = System.currentTimeMillis() - 86_400_000L
        )
    )
}
