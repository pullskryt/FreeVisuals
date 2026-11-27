package dev.freevisuals.client.cosmetic;

import org.joml.*;

/** Analytic leg capsules in the torso's local frame, including the current run/crouch pose. */
public final class MantleCollision {
    private final Vector3f[] start=new Vector3f[2],end=new Vector3f[2];
    public MantleCollision(Matrix4fc body,Matrix4fc left,Matrix4fc right){
        Matrix4f inverse=new Matrix4f(body).invert();int i=0;
        for(Matrix4fc leg:new Matrix4fc[]{left,right}){Matrix4f m=new Matrix4f(inverse).mul(leg);start[i]=m.transformPosition(new Vector3f(0,-.03f,0));end[i]=m.transformPosition(new Vector3f(0,-.72f,0));i++;}
    }
    public Vector3f push(Vector3f point){
        for(int i=0;i<2;i++){
            Vector3f a=start[i],b=end[i];float dx=b.x-a.x,dy=b.y-a.y,len=dx*dx+dy*dy,t=len<1e-8?0:java.lang.Math.clamp(((point.x-a.x)*dx+(point.y-a.y)*dy)/len,0,1);
            float x=a.x+dx*t,y=a.y+dy*t,z=a.z+(b.z-a.z)*t,d=(float)java.lang.Math.hypot(point.x-x,point.y-y),radius=.19f;
            if(d<radius){float surface=z+(float)java.lang.Math.sqrt(radius*radius-d*d)+.035f;point.z=java.lang.Math.max(point.z,surface);}
            else if(d<.29f){float weight=1-(d-radius)/.1f;weight=weight*weight*(3-2*weight);point.z+=java.lang.Math.max(0,z+.035f-point.z)*weight;}
        }
        return point;
    }
}
