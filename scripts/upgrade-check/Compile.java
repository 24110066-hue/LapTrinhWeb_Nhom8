import javax.tools.*;
import com.sun.source.util.JavacTask;
import java.io.*;
import java.nio.file.*;
import java.util.*;
class Compile {
 public static void main(String[] a)throws Exception{
  var c=ToolProvider.getSystemJavaCompiler();
  if(c==null)throw new IllegalStateException("No system compiler");
  if(a[0].equals("compile")){
   int r=c.run(null,System.out,System.err,Arrays.copyOfRange(a,1,a.length));
   if(r!=0)System.exit(r);
  }else{
   var diagnostics=new DiagnosticCollector<JavaFileObject>();
   try(var fm=c.getStandardFileManager(diagnostics,null,java.nio.charset.StandardCharsets.UTF_8)){
    var files=new ArrayList<File>();
    for(int i=1;i<a.length;i++)try(var st=Files.walk(Path.of(a[i]))){
      st.filter(p->p.toString().endsWith(".java")).forEach(p->files.add(p.toFile()));
    }
    var task=(JavacTask)c.getTask(null,fm,diagnostics,List.of("-source","17","-proc:none"),null,fm.getJavaFileObjectsFromFiles(files));
    int n=0;for(var unit:task.parse())n++;
    var errors=diagnostics.getDiagnostics().stream().filter(d->d.getKind()==Diagnostic.Kind.ERROR).toList();
    System.out.println("Parsed Java files: "+n+"; syntax errors: "+errors.size());
    errors.forEach(System.out::println);if(!errors.isEmpty())System.exit(1);
   }
  }
 }
}
