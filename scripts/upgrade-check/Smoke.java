import java.util.*;
import java.math.BigDecimal;
import java.nio.file.*;
import vn.pcstore.service.*;
import static vn.pcstore.service.BuildPlanner.Slot.*;
class Smoke {
 static BigDecimal b(long v){return BigDecimal.valueOf(v);}
 static BuildPlanner.Part p(long id,BuildPlanner.Slot s,String spec,long price,int stock){return new BuildPlanner.Part(id,s,"Mẫu "+id,spec,b(price),stock);}
 static void check(boolean condition,String label){if(!condition)throw new AssertionError(label); System.out.println("PASS "+label);}
 public static void main(String[] a)throws Exception{
  var parts=List.of(p(1,CPU,"AM4",200,2),p(2,BOARD,"AM4 DDR4",150,2),p(3,RAM,"DDR4",100,2),
   p(4,SSD,"NVMe",80,2),p(5,GPU,"8GB",300,2),p(6,PSU,"650W",120,2),p(7,CASE,"mATX",50,2),
   p(8,BOARD,"LGA1700 DDR5",10,2),p(9,RAM,"DDR5",5,2),p(10,GPU,"",1,0));
  var plan=BuildPlanner.recommend(parts,b(1000),"gaming");
  check(plan.complete()&&plan.total().compareTo(b(1000))==0,"7 components within exact budget");
  check(plan.check().knownMatches()==2&&plan.check().conflicts().isEmpty(),"confirmed socket and DDR");
  check(plan.parts().stream().noneMatch(x->x.id()==10),"out of stock excluded");
  var low=BuildPlanner.recommend(parts,b(120),"office");
  check(!low.complete()&&low.total().compareTo(b(120))<=0,"low budget returns safe partial");
  check(BuildPlanner.evaluate(List.of(parts.get(0),parts.get(7),parts.get(2))).check().conflicts().size()==2,"both mismatch checks");
  check(BuildPlanner.evaluate(List.of(p(1,CPU,"không rõ",1,1),parts.get(1))).check().notes().get(0).contains("Chưa đủ"),"unknown spec not assumed");
  check(BuildPlanner.slot("PC Gaming")==null && BuildPlanner.slot("Nguồn máy tính")==PSU,"category mapping");
  try{BuildPlanner.evaluate(List.of(parts.get(0),p(99,CPU,"AM5",1,1)));throw new AssertionError("duplicate");}catch(IllegalArgumentException e){System.out.println("PASS duplicate slot rejected");}
  try{BuildPlanner.recommend(parts,b(0),"gaming");throw new AssertionError("budget");}catch(IllegalArgumentException e){System.out.println("PASS invalid budget rejected");}
  var rows=new ArrayList<ReceiptPdf.Line>();
  for(int i=0;i<35;i++)rows.add(new ReceiptPdf.Line("Linh kiện mẫu "+i+" — Tiếng Việt có dấu, bộ nhớ và phụ kiện công nghệ",2,b(100000),b(200000)));
  var r=new ReceiptPdf.Receipt(123,"02/01/2027 14:00","Cửa hàng PCStore minh họa","Nguyễn Văn A, 0900000000, TP. Hồ Chí Minh","Đã giao","COD","Đã thanh toán",rows,b(7000000),b(100000),b(30000),b(6930000),"DEMO");
  byte[] pdf=ReceiptPdf.render(r);check(new String(pdf,0,8,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-1.4"),"PDF header");
  Files.write(Path.of(a[0]),pdf);
 }
}
