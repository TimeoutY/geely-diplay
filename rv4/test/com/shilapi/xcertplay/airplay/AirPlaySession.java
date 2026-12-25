package com.shilapi.xcertplay.airplay;
import java.util.*;
public class AirPlaySession {
 public final List<Integer> x=new ArrayList<>();
 public boolean sendTouch(List<AirPlayContact> points,long stamp){var c=points.get(0);x.add(c.getDown()?(int)(c.getX()*1024):-1);return true;}
}
