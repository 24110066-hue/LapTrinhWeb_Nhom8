package vn.pcstore.service;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * Standalone PDF receipt renderer using only Java 17. Each A4 page is drawn at
 * 144 dpi with a bundled Vietnamese-capable font, then embedded as a JPEG.
 * No external HTTP call, browser automation or third-party PDF dependency.
 * Text is rasterized, so this is a receipt for viewing/printing, not a searchable tax invoice.
 */
public final class ReceiptPdf {
  private ReceiptPdf() {}
  public record Line(String name, int quantity, BigDecimal unit, BigDecimal total) {}
  public record Receipt(long id, String time, String shop, String address, String status,
      String method, String payment, List<Line> lines, BigDecimal subtotal,
      BigDecimal discount, BigDecimal shipping, BigDecimal total, String coupon) {}
  private static final Color INK = new Color(22,37,61), BLUE = new Color(35,78,194),
      MUTED = new Color(86,101,122), LINE = new Color(222,230,240);
  private static final int W=595,H=842,SCALE=2,LEFT=42,RIGHT=553;
  private static Font font(String file) throws IOException {
    try (var in=ReceiptPdf.class.getResourceAsStream("/fonts/" + file)) {
      if (in == null) throw new IOException("Thiếu font PDF");
      return Font.createFont(Font.TRUETYPE_FONT,in);
    } catch (FontFormatException e) { throw new IOException("Font PDF không hợp lệ",e); }
  }
  public static byte[] render(Receipt r) throws IOException {
    return new Layout(r, font("DejaVuSans.ttf"), font("DejaVuSans-Bold.ttf")).render();
  }
  private static String value(String s) { return s == null || s.isBlank() ? "—" : s; }
  private static String money(BigDecimal n) {
    return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(n) + " ₫";
  }
  private static final class Layout {
    final Receipt r; final Font normal,bold;
    final List<byte[]> pages=new ArrayList<>(); BufferedImage img; Graphics2D g; int y;
    Layout(Receipt r,Font normal,Font bold){this.r=r;this.normal=normal;this.bold=bold;}
    void text(String s,int x,int baseline,int size,boolean strong,Color color){
      g.setColor(color);g.setFont((strong?bold:normal).deriveFont((float)size));g.drawString(s,x,baseline);
    }
    void right(String s,int x,int baseline,int size,boolean strong,Color color){
      g.setFont((strong?bold:normal).deriveFont((float)size));
      text(s,x-g.getFontMetrics().stringWidth(s),baseline,size,strong,color);
    }
    List<String> wrap(String str,int width,int size,boolean strong){
      g.setFont((strong?bold:normal).deriveFont((float)size));
      var fm=g.getFontMetrics();
      var result=new ArrayList<String>();
      // Wrap on code points, break the whitespace where possible (long SKU/name safe).
      for(String paragraph:value(str).replace("\r","").split("\n",-1)){
        StringBuilder current=new StringBuilder();
        for(String word:paragraph.strip().split("\\s+")){
          if(word.isEmpty())continue;
          String trial=(current.length()>0?current+" ":"")+word;
          if(fm.stringWidth(trial)<=width){current.setLength(0);current.append(trial);continue;}
          if(current.length()>0){result.add(current.toString());current.setLength(0);}
          for(int i=0;i<word.length();){
            int cp=word.codePointAt(i);String c=new String(Character.toChars(cp));i+=Character.charCount(cp);
            if(current.length()>0&&fm.stringWidth(current+c)>width){result.add(current.toString());current.setLength(0);}
            current.append(c);
          }
        }
        result.add(current.toString());
      }
      return result;
    }
    void line(int y){g.setColor(LINE);g.drawLine(LEFT,y,RIGHT,y);}
    void start() {
      img=new BufferedImage(W*SCALE,H*SCALE,BufferedImage.TYPE_INT_RGB);
      g=img.createGraphics();g.scale(SCALE,SCALE);
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setColor(Color.WHITE);g.fillRect(0,0,W,H);
      g.setColor(BLUE);g.fillRect(0,0,W,8);
      text("PCSTORE",LEFT,44,20,true,BLUE);
      right("ĐƠN #" + r.id(),RIGHT,42,12,true,INK);
      text("PHIẾU THÔNG TIN ĐƠN HÀNG",LEFT,78,18,true,INK);
      text("Chứng từ minh họa đồ án — không phải hóa đơn điện tử GTGT",LEFT,97,10,false,MUTED);
      line(110);y=132;
    }
    void finish() throws IOException{
      line(796);text("PCSTORE · Lập trình Web",LEFT,813,9,false,MUTED);
      right("Trang " + (pages.size()+1),RIGHT,813,9,false,MUTED);
      g.dispose();var b=new ByteArrayOutputStream();
      if(!ImageIO.write(img,"jpg",b))throw new IOException("Không có JPEG encoder");
      pages.add(b.toByteArray());img=null;
    }
    void ensure(int needed) throws IOException {if(y+needed>778){finish();start();}}
    void field(String key,String s) throws IOException{
      var lines=wrap(value(s),RIGHT-LEFT-130,10,false);
      for(int i=0;i<lines.size();i++){
        ensure(16);if(i==0)text(key,LEFT,y,10,true,MUTED);
        text(lines.get(i),LEFT+130,y,10,false,INK);y+=15;
      }y+=3;
    }
    void tableHead() throws IOException{
      ensure(26);g.setColor(new Color(235,241,253));g.fillRoundRect(LEFT,y-13,RIGHT-LEFT,23,6,6);
      text("Sản phẩm",LEFT+7,y+2,10,true,INK);right("SL",305,y+2,10,true,INK);
      right("Đơn giá",414,y+2,10,true,INK);right("Thành tiền",RIGHT-7,y+2,10,true,INK);y+=23;
    }
    void row(Line l) throws IOException{
      var lines=wrap(l.name(),230,10,false);int needed=Math.max(32,lines.size()*14+10);
      if(y+needed>778){finish();start();tableHead();}
      int top=y;text(lines.get(0),LEFT+7,y,10,false,INK);
      for(int i=1;i<lines.size();i++)text(lines.get(i),LEFT+7,y+i*14,10,false,INK);
      right(Integer.toString(l.quantity()),305,top,10,false,INK);
      right(money(l.unit()),414,top,10,false,INK);right(money(l.total()),RIGHT-7,top,10,false,INK);
      y+=needed;line(y-11);
    }
    void amount(String key,BigDecimal n,boolean total) throws IOException{
      ensure(25);text(key,LEFT+235,y,total?12:10,total,INK);
      right(money(n),RIGHT-7,y,total?15:10,total,total?BLUE:INK);y+=22;
    }
    byte[] render() throws IOException{
      start();field("Thời gian đặt:",r.time());field("Cửa hàng:",r.shop());field("Giao hàng:",r.address());
      field("Trạng thái đơn:",r.status());field("Phương thức:",r.method());field("Thanh toán:",r.payment());field("Mã giảm giá:",r.coupon());
      y+=10;tableHead();for(var l:r.lines())row(l);ensure(112);y+=10;
      amount("Tiền hàng",r.subtotal(),false);amount("Giảm giá",r.discount().negate(),false);
      amount("Phí vận chuyển",r.shipping(),false);line(y-10);y+=6;amount("Tổng đơn hàng",r.total(),true);
      y+=8;for(String s:wrap("Giá trị từ dữ liệu được lưu ở thời điểm đặt hàng. Trạng thái thanh toán được ghi nhận tại thời điểm tải phiếu; phiếu không tự xác nhận giao dịch.",RIGHT-LEFT,9,false)){
        ensure(14);text(s,LEFT,y,9,false,MUTED);y+=13;
      }
      finish();return pdf(pages);
    }
  }

  /** Minimal PDF 1.4 writer; all streams have explicit lengths and xref offsets. */
  private static byte[] pdf(List<byte[]> images) throws IOException {
    var out=new ByteArrayOutputStream();
    ascii(out,"%PDF-1.4\n%");out.write(new byte[]{(byte)0xe2,(byte)0xe3,(byte)0xcf,(byte)0xd3});ascii(out,"\n");
    int count=2+images.size()*3;int[] offsets=new int[count+1];
    object(out,offsets,1,"<< /Type /Catalog /Pages 2 0 R >>");
    StringBuilder kids=new StringBuilder();
    for(int i=0;i<images.size();i++)kids.append(3+i*3).append(" 0 R ");
    object(out,offsets,2,"<< /Type /Pages /Kids ["+kids+"] /Count "+images.size()+" >>");
    for(int i=0;i<images.size();i++){
      int page=3+i*3,im=page+1,content=page+2;
      object(out,offsets,page,"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "+W+" "+H+"] /Resources << /XObject << /Im0 "+im+" 0 R >> >> /Contents "+content+" 0 R >>");
      stream(out,offsets,im,"/Type /XObject /Subtype /Image /Width "+(W*SCALE)+" /Height "+(H*SCALE)+" /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode",images.get(i));
      stream(out,offsets,content,"",("q "+W+" 0 0 "+H+" 0 0 cm /Im0 Do Q\n").getBytes(StandardCharsets.US_ASCII));
    }
    int xref=out.size();ascii(out,"xref\n0 "+(count+1)+"\n0000000000 65535 f \n");
    for(int i=1;i<=count;i++)ascii(out,String.format(Locale.ROOT,"%010d 00000 n \n",offsets[i]));
    ascii(out,"trailer\n<< /Size "+(count+1)+" /Root 1 0 R >>\nstartxref\n"+xref+"\n%%EOF\n");
    return out.toByteArray();
  }
  private static void ascii(ByteArrayOutputStream out,String s)throws IOException{out.write(s.getBytes(StandardCharsets.US_ASCII));}
  private static void object(ByteArrayOutputStream out,int[] offsets,int id,String body)throws IOException {
    offsets[id]=out.size();ascii(out,id+" 0 obj\n"+body+"\nendobj\n");
  }
  private static void stream(ByteArrayOutputStream out,int[] offsets,int id,String dict,byte[] bytes)throws IOException{
    offsets[id]=out.size();ascii(out,id+" 0 obj\n<< "+dict+" /Length "+bytes.length+" >>\nstream\n");
    out.write(bytes);ascii(out,"\nendstream\nendobj\n");
  }
}
