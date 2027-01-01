import java.math.BigDecimal;
import java.util.*;
import vn.pcstore.service.CatalogChatSearch;
import vn.pcstore.service.CatalogChatSearch.Item;

public final class CatalogChatSearchSmoke {
  static int count;
  static void check(boolean ok, String name) {
    if (!ok) throw new AssertionError(name);
    System.out.println("PASS " + name); count++;
  }
  static Item item(long id, String name, String brand, String category, long price, int discount, int stock, long sold) {
    return new Item(id, name, brand, "SAMPLE-" + id, category, "Shop demo", BigDecimal.valueOf(price), discount, stock, sold, 4.5);
  }
  static List<Item> find(String q, String previous, List<Item> db) {
    return CatalogChatSearch.find(CatalogChatSearch.request(q, previous), db).items();
  }
  static boolean has(String q, List<Item> db, long id) {
    return find(q, "", db).stream().anyMatch(p -> p.id() == id);
  }
  public static void main(String[] args) {
    List<Item> db = new ArrayList<>(List.of(
      item(38,"Chuột Razer DeathAdder","Razer","Chuột",350000,0,7,0),
      item(39,"Màn hình LG UltraGear 144Hz","LG","Màn hình",3000000,10,3,0),
      item(40,"Tai nghe Logitech G435","Logitech","Tai nghe",999000,0,4,0),
      item(41,"Ghế Gaming Alpha","Alpha","Ghế Gaming",2400000,0,1,0),
      item(42,"GeForce RTX 4060 Ti","NVIDIA","Card đồ họa",8000000,5,2,1),
      item(43,"GeForce RTX 4060","NVIDIA","Card đồ họa",6500000,0,2,2),
      item(44,"RAM Kingston 16GB","Kingston","RAM",900000,0,0,100),
      item(45,"Bộ lưu điện APC BX650","APC","Bộ lưu điện",1200000,0,2,0),
      item(46,"SSD Samsung 1TB","Samsung","SSD",2000000,0,3,0)
    ));
    check(has("Chuột Razer DeathAdder còn hàng không?",db,38),"exact Razer DeathAdder (new category)");
    check(has("chuot razer deathadder gia bao nhieu",db,38),"accent-free product lookup");
    check(has("Razer DeathAdder",db,38),"unlisted brand/model text");
    check(has("Chuột dưới 350.000 đồng",db,38),"dotted VND budget");
    check(!has("Chuột dưới 300k",db,38),"strict budget");
    check(has("màn hình dưới 2,8 triệu",db,39),"monitor sale price");
    check(has("ma hinh",db,39),"reported monitor typo");
    check(has("tai nghe Logitech",db,40),"headset");
    check(has("Ghe gaming gia bao nhieu",db,41),"gaming chair");
    check(has("Bộ lưu điện",db,45),"arbitrary category from DB");
    check(has("BX650",db,45),"new alphanumeric model");
    check(has("SP000038",db,38),"display product code");
    check(has("SAMPLE-38",db,38),"SKU");
    check(has("VGA dưới 8 triệu",db,42),"GPU alias and discounted budget");
    check(!has("RTX 4060 Ti",db,43),"no false Ti variant");
    check(find("RTX 9999","",db).isEmpty(),"no unrelated result");
    check(find("RAM","",db).isEmpty(),"exclude out-of-stock");
    check(CatalogChatSearch.find(CatalogChatSearch.request("RAM",""),db).matchingOutOfStock(),"know exact match is out of stock");
    check(find("Dưới 500k thì sao?","Chuột Razer",db).get(0).id()==38,"follow-up retains brand and category");
    check(find("Xin chào","Chuột",db).isEmpty(),"greeting doesn't inherit query");
    check(find("Giá bao nhiêu?","Chuột Razer DeathAdder",db).get(0).stock()==7,"price follow-up");
    for(int i=0;i<100;i++) db.add(item(100+i,"Chuột mẫu "+i,"Other","Chuột",100000,0,5,10000));
    check(find("Razer DeathAdder","",db).get(0).id()==38,"match before limiting 100 popular items");
    db.add(item(300,"Webcam AVerMedia PW315","AVerMedia","Camera máy tính",990000,0,4,0));
    check(has("Webcam AVerMedia PW315",db,300),"new vendor item without code changes");
    db.set(0,item(38,"Chuột Razer DeathAdder","Razer","Chuột",400000,10,5,0));
    check(find("Razer DeathAdder","",db).get(0).salePrice().intValueExact()==360000
         && find("Razer DeathAdder","",db).get(0).stock()==5,"fresh price/stock snapshot");
    db.remove(0);
    check(find("Razer DeathAdder","",db).isEmpty(),"removed product not recommended");
    System.out.println("PASS "+count+"/"+count+" catalog checks");
  }
}
