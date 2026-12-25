package android.media;
import java.util.*;
public class MediaCodec{
 public static class BufferInfo {public int flags,size;public long presentationTimeUs;}
 public List<Integer> shown=new ArrayList<>(); public int next=-1,released;
 public int dequeueOutputBuffer(BufferInfo i,long us){int out=next;next=-1;return out;}
 public void releaseOutputBuffer(int index,boolean render){released++;if(render)shown.add(index);}
}
