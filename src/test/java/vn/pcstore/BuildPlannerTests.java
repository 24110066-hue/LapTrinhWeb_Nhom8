package vn.pcstore;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import vn.pcstore.service.BuildPlanner;
import static vn.pcstore.service.BuildPlanner.Slot.*;

class BuildPlannerTests {
  private static BuildPlanner.Part part(long id, BuildPlanner.Slot slot, String specs, long price) {
    return new BuildPlanner.Part(id, slot, "Demo "+id, specs, BigDecimal.valueOf(price), 4);
  }
  private static List<BuildPlanner.Part> catalog() {
    return List.of(part(1,CPU,"Socket: AM4",200),part(2,BOARD,"AM4 DDR4",150),
        part(3,RAM,"DDR4",100),part(4,SSD,"NVMe",80),part(5,GPU,"8GB",300),
        part(6,PSU,"650W",120),part(7,CASE,"mATX",50),part(8,BOARD,"LGA1700 DDR5",10),
        part(9,RAM,"DDR5",5),new BuildPlanner.Part(10,GPU,"Hết hàng","",BigDecimal.ONE,0));
  }
  @Test void choosesCompleteAffordableBuildWithoutConflictingSocketOrRam() {
    var p=BuildPlanner.recommend(catalog(),BigDecimal.valueOf(1000),"gaming");
    assertThat(p.complete()).isTrue();
    assertThat(p.total()).isEqualByComparingTo("1000");
    assertThat(p.parts()).extracting(BuildPlanner.Part::id).containsExactly(1L,2L,3L,4L,5L,6L,7L);
    assertThat(p.check().knownMatches()).isEqualTo(2);
    assertThat(p.check().conflicts()).isEmpty();
  }
  @Test void lowBudgetDoesNotInventProductsOrExceedBudget() {
    var p=BuildPlanner.recommend(catalog(),BigDecimal.valueOf(120),"office");
    assertThat(p.complete()).isFalse();
    assertThat(p.total()).isLessThanOrEqualTo(BigDecimal.valueOf(120));
    assertThat(p.parts()).allMatch(x -> x.stock()>0);
  }
  @Test void explicitConflictAndUnknownMetadataAreDifferent() {
    var p=BuildPlanner.evaluate(List.of(part(1,CPU,"AM4",100),part(2,BOARD,"LGA1700 DDR4",100),
        part(3,RAM,"DDR5",100)));
    assertThat(p.check().conflicts()).hasSize(2);
    var unknown=BuildPlanner.evaluate(List.of(part(1,CPU,"Không rõ",100),part(2,BOARD,"DDR4",100)));
    assertThat(unknown.check().conflicts()).isEmpty();
    assertThat(unknown.check().notes()).anyMatch(x->x.contains("Chưa đủ dữ liệu"));
  }
  @Test void duplicateSlotsAndInvalidBudgetsAreRejected() {
    assertThatThrownBy(()->BuildPlanner.evaluate(List.of(part(1,CPU,"AM4",100),part(2,CPU,"AM4",100))))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->BuildPlanner.recommend(catalog(),BigDecimal.ZERO,"gaming"))
        .isInstanceOf(IllegalArgumentException.class);
  }
  @Test void categoryMappingDoesNotConfuseWholePcWithCpu() {
    assertThat(BuildPlanner.slot("PC Gaming")).isNull();
    assertThat(BuildPlanner.slot("Nguồn máy tính")).isEqualTo(PSU);
    assertThat(BuildPlanner.slot("Vỏ case")).isEqualTo(CASE);
    assertThat(BuildPlanner.slot("Card đồ họa")).isEqualTo(GPU);
  }
}
