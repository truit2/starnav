package com.starnav.client.ocr;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/** Small offline MLP trained from license-clean procedurally generated pen gestures. */
public final class GlyphOcr {
    private static final int MAGIC = 0x534E4F43;
    private static final int SIDE = 28;
    private static final Model MODEL = load();
    private GlyphOcr() {}

    public static String classify(List<int[]> points) {
        if (MODEL == null || points == null || points.size() < 2) return "";
        float[] input = rasterize(points);
        float[] a = input;
        for (int layer=0; layer<MODEL.weights.length; layer++) {
            float[][] w = MODEL.weights[layer]; float[] b=MODEL.biases[layer];
            float[] next=new float[b.length];
            for(int j=0;j<next.length;j++) {
                float sum=b[j];
                for(int i=0;i<a.length;i++) sum += a[i]*w[i][j];
                next[j] = layer==MODEL.weights.length-1 ? sum : Math.max(0f,sum);
            }
            a=next;
        }
        int best=0; float max=a[0];
        for(int i=1;i<a.length;i++) if(a[i]>max){max=a[i];best=i;}
        // A conservative confidence gate avoids inserting obvious noise strokes.
        float denom=0f; for(float v:a) denom += (float)Math.exp(Math.max(-30f,Math.min(30f,v-max)));
        float confidence=1f/denom;
        return confidence < 0.36f ? "" : String.valueOf(MODEL.labels[best]);
    }

    private static float[] rasterize(List<int[]> points) {
        int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,maxY=Integer.MIN_VALUE;
        for(int[] p:points){minX=Math.min(minX,p[0]);maxX=Math.max(maxX,p[0]);minY=Math.min(minY,p[1]);maxY=Math.max(maxY,p[1]);}
        float width=Math.max(1,maxX-minX), height=Math.max(1,maxY-minY);
        float scale=20f/Math.max(width,height);
        float ox=(SIDE-width*scale)/2f, oy=(SIDE-height*scale)/2f;
        float[] image=new float[SIDE*SIDE];
        if(points.size()==1) dot(image,ox+(points.get(0)[0]-minX)*scale,oy+(points.get(0)[1]-minY)*scale);
        for(int i=1;i<points.size();i++){
            int[] p0=points.get(i-1),p1=points.get(i);
            float x0=ox+(p0[0]-minX)*scale,y0=oy+(p0[1]-minY)*scale;
            float x1=ox+(p1[0]-minX)*scale,y1=oy+(p1[1]-minY)*scale;
            int steps=Math.max(1,(int)Math.ceil(Math.max(Math.abs(x1-x0),Math.abs(y1-y0))*2));
            for(int s=0;s<=steps;s++){float t=(float)s/steps;dot(image,x0+(x1-x0)*t,y0+(y1-y0)*t);}
        }
        return image;
    }
    private static void dot(float[] image,float x,float y){
        int cx=Math.round(x),cy=Math.round(y);
        for(int yy=cy-1;yy<=cy+1;yy++)for(int xx=cx-1;xx<=cx+1;xx++)if(xx>=0&&xx<SIDE&&yy>=0&&yy<SIDE){float d=(xx-x)*(xx-x)+(yy-y)*(yy-y);if(d<=1.8f)image[yy*SIDE+xx]=1f;}
    }
    private static Model load(){
        try(InputStream raw=GlyphOcr.class.getResourceAsStream("/assets/starnav/ocr/glyph_model.bin")){
            if(raw==null)return null;
            DataInputStream in=new DataInputStream(raw);
            if(in.readInt()!=MAGIC)return null;
            int input=in.readInt(),h1=in.readInt(),h2=in.readInt(),out=in.readInt();
            if(input!=SIDE*SIDE||h1<1||h2<1||out<1||out>64)return null;
            char[] labels=new char[out];for(int i=0;i<out;i++)labels[i]=in.readChar();
            int[] sizes={input,h1,h2,out};float[][][] weights=new float[3][][];float[][] biases=new float[3][];
            for(int l=0;l<3;l++){weights[l]=new float[sizes[l]][sizes[l+1]];for(int i=0;i<sizes[l];i++)for(int j=0;j<sizes[l+1];j++)weights[l][i][j]=in.readFloat();}
            for(int l=0;l<3;l++){biases[l]=new float[sizes[l+1]];for(int j=0;j<sizes[l+1];j++)biases[l][j]=in.readFloat();}
            return new Model(labels,weights,biases);
        }catch(IOException|RuntimeException e){return null;}
    }
    private static final class Model {
        final char[] labels; final float[][][] weights; final float[][] biases;
        Model(char[] labels,float[][][] weights,float[][] biases){this.labels=labels;this.weights=weights;this.biases=biases;}
    }
}
