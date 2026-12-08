package app;
import jakarta.servlet.http.HttpSession;
import java.io.*;
import java.security.Principal;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class Web {
  public record Q(int id, String category, String diff, String type, String text, List<String> options, String answer, String why) {}
  public record Review(String text, String yours, String answer, String why, boolean ok) {}
  record Run(List<Q> questions, String category, String diff, boolean practice, long start) implements java.io.Serializable {}

  private final List<Q> bank = new ArrayList<>();
  private final Players players;
  private final Attempts attempts;
  private final PasswordEncoder encoder;

  Web(Players players, Attempts attempts, PasswordEncoder encoder) throws IOException {
    this.players = players; this.attempts = attempts; this.encoder = encoder;
    try (var in = new BufferedReader(new InputStreamReader(new ClassPathResource("questions.txt").getInputStream(), "UTF-8"))) {
      in.lines().filter(l -> !l.isBlank()).forEach(l -> {
        String[] p = l.split("\\|", -1);
        bank.add(new Q(bank.size(), p[0], p[1], p[2], p[3], p[4].isEmpty() ? List.of() : List.of(p[4].split(";")), p[5], p[6]));
      });
    }
  }

  @GetMapping("/login") String login() { return "auth"; }

  @PostMapping("/register") String register(@RequestParam String username, @RequestParam String password) {
    String name = username.trim().toLowerCase();
    if (!name.matches("[a-z0-9_]{3,20}") || password.length() < 8 || password.length() > 64 || players.existsById(name))
      return "redirect:/login?taken";
    Player p = new Player(); p.username = name; p.password = encoder.encode(password); players.save(p);
    return "redirect:/login?joined";
  }

  @GetMapping("/") String home(Principal who, Model m) {
    var mine = attempts.findByUsernameOrderByMadeDesc(who.getName());
    int points = mine.stream().mapToInt(a -> a.points).sum();
    int best = mine.stream().mapToInt(a -> a.percent).max().orElse(0);
    var categories = bank.stream().map(Q::category).distinct().toList();
    // Recommendation: first untried category, otherwise the weakest average.
    String pick = categories.stream().min(Comparator.comparingDouble(c ->
        mine.stream().filter(a -> a.category.equals(c)).mapToInt(a -> a.percent).average().orElse(-1))).orElse("");
    // Adaptive difficulty from the latest score.
    String level = mine.isEmpty() ? "Easy" : mine.get(0).percent >= 80 ? "Hard" : mine.get(0).percent >= 50 ? "Medium" : "Easy";
    var badges = new ArrayList<String>();
    if (!mine.isEmpty()) badges.add("🫧 First sip");
    if (best == 100) badges.add("💯 No cap");
    if (mine.size() >= 5) badges.add("🔥 On a roll");
    if (points >= 100) badges.add("👑 Main character");
    var graph = new ArrayList<>(mine.stream().limit(12).map(a -> a.percent).toList());
    Collections.reverse(graph);
    m.addAttribute("who", who.getName()); m.addAttribute("history", mine); m.addAttribute("points", points);
    m.addAttribute("best", best); m.addAttribute("avg", Math.round(mine.stream().mapToInt(a -> a.percent).average().orElse(0)));
    m.addAttribute("categories", categories); m.addAttribute("pick", pick); m.addAttribute("level", level);
    m.addAttribute("badges", badges); m.addAttribute("graph", graph);
    return "home";
  }

  @PostMapping("/start") String start(@RequestParam String category, @RequestParam String diff,
      @RequestParam(defaultValue = "false") boolean practice, HttpSession session) {
    var pool = new ArrayList<>(bank.stream().filter(q -> q.category().equals(category) && (diff.equals("Mixed") || q.diff().equals(diff))).toList());
    if (pool.isEmpty()) return "redirect:/";
    Collections.shuffle(pool);
    session.setAttribute("run", new Run(new ArrayList<>(pool.subList(0, Math.min(5, pool.size()))), category, diff, practice, System.currentTimeMillis()));
    return "redirect:/quiz";
  }

  @GetMapping("/quiz") String quiz(HttpSession session, Model m) {
    if (!(session.getAttribute("run") instanceof Run run)) return "redirect:/";
    long used = (System.currentTimeMillis() - run.start()) / 1000;
    m.addAttribute("questions", run.questions()); m.addAttribute("category", run.category());
    m.addAttribute("left", run.practice() ? -1 : Math.max(0, run.questions().size() * 30 - used));
    return "quiz";
  }

  @PostMapping("/submit") String submit(@RequestParam Map<String, String> form, HttpSession session, Principal who, RedirectAttributes flash) {
    if (!(session.getAttribute("run") instanceof Run run)) return "redirect:/";
    session.removeAttribute("run");
    long secs = (System.currentTimeMillis() - run.start()) / 1000;
    boolean late = !run.practice() && secs > run.questions().size() * 30 + 15;
    Attempt a = new Attempt();
    a.username = who.getName(); a.category = run.category(); a.diff = run.diff(); a.secs = secs;
    var review = new ArrayList<Review>();
    for (Q q : run.questions()) {
      String yours = late ? "" : form.getOrDefault("q" + q.id(), "").trim();
      boolean ok = yours.equalsIgnoreCase(q.answer());
      if (yours.isEmpty()) a.skipped++; else if (ok) a.right++; else a.wrong++;
      review.add(new Review(q.text(), yours.isEmpty() ? "Skipped" : yours, q.answer(), q.why(), ok));
    }
    a.points = a.right * 4 - (run.practice() ? 0 : a.wrong);
    a.percent = a.right * 100 / run.questions().size();
    if (!run.practice()) attempts.save(a);
    flash.addFlashAttribute("a", a); flash.addFlashAttribute("review", review); flash.addFlashAttribute("practice", run.practice());
    return "redirect:/result";
  }

  @GetMapping("/result") String result(Model m) { return m.containsAttribute("a") ? "result" : "redirect:/"; }

  @GetMapping("/leaderboard") String board(Model m) {
    m.addAttribute("leaders", attempts.leaders().stream().limit(10).toList());
    return "board";
  }
}
