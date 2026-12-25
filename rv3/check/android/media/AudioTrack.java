package android.media;
public class AudioTrack {
 public int frame,underruns,pauses;
 public int getPlaybackHeadPosition(){return frame;}
 public int getUnderrunCount(){if(android.os.Build.VERSION.SDK_INT<24)throw new AssertionError("Unsupported API");return underruns;}
 public int plays,bytes; public void play(){plays++;} public int getState(){return 1;} public int getPlayState(){return 3;} public int write(byte[] data,int offset,int size){bytes+=size;return size;}
 public void pause(){pauses++;}
}
