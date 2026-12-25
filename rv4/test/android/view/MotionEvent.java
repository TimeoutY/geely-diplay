package android.view;
public class MotionEvent {
 int action, x;
 public MotionEvent(int action,int x){this.action=action;this.x=x;}
 public int getActionMasked(){return action;}
 public int getActionIndex(){return 0;}
 public int getPointerCount(){return 1;}
 public float getX(int i){return x;} public float getX(){return x;}
 public float getY(int i){return 300;} public float getY(){return 300;}
}
