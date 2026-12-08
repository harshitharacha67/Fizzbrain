package app;
import jakarta.persistence.*;
import java.time.Instant;
@Entity public class Attempt {
  @Id @GeneratedValue public Long id;
  public String username, category, diff;
  @Column(name = "right_count") public int right;
  @Column(name = "wrong_count") public int wrong;
  @Column(name = "skipped_count") public int skipped;
  @Column(name = "score_percent") public int percent;
  public int points;
  public long secs;
  public Instant made = Instant.now();
}
