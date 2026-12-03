package dev.freevisuals.client.cosmetic;

import dev.freevisuals.client.render.NativeMesh;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** The game and RMB preview share the same model parts and animation pivots. */
public final class PetRenderer implements AutoCloseable {
    private final NativeMesh body=new NativeMesh(),face=new NativeMesh(),ears=new NativeMesh(),tail=new NativeMesh();
    public void draw(PetModels.Model model,Matrix4fc matrix,int type,float age,float motion){
        body.draw(model.body(),matrix,0);face.draw(model.face(),matrix,0);
        if(model.ears().vertices()>0){
            var earPose=new Matrix4f(matrix).translate(0,.205f,0).rotateX((float)Math.sin(age*2.7)*(type==3?.075f:.05f)*motion).translate(0,-.205f,0);
            ears.draw(model.ears(),earPose,0);
        }
        if(model.tail().vertices()>0){
            var tailPose=new Matrix4f(matrix);
            if(type==5)tailPose.translate(0,-.015f,.23f).rotateY((float)Math.sin(age*7)*.5f*motion).translate(0,.015f,-.23f);
            tail.draw(model.tail(),tailPose,0);
        }
    }
    public void close(){body.close();face.close();ears.close();tail.close();}
}
