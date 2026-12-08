package app;
import java.util.List;
import org.springframework.data.jpa.repository.*;
public interface Attempts extends JpaRepository<Attempt, Long> {
  List<Attempt> findByUsernameOrderByMadeDesc(String username);
  @Query("select a.username, sum(a.points) from Attempt a group by a.username order by sum(a.points) desc")
  List<Object[]> leaders();
}
