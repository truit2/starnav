package com.starnav.client.ocr;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Offline multi-stroke point-cloud recognizer for the diary's small math alphabet. */
public final class GestureRecognizer {
    private static final List<Glyph> GLYPHS = templates();
    private GestureRecognizer() {}

    public static String recognizeEquation(List<List<int[]>> strokes) {
        List<List<List<int[]>>> clusters = cluster(strokes);
        mergeDivisionSigns(clusters);
        clusters.sort(Comparator.comparingDouble(GestureRecognizer::centerX));
        StringBuilder text = new StringBuilder();
        for (List<List<int[]>> cluster : clusters) {
            String punctuation = tinyPunctuation(cluster);
            text.append(punctuation == null ? recognizeGlyph(cluster) : punctuation);
        }
        return text.toString();
    }

    private static String recognizeGlyph(List<List<int[]>> strokes) {
        if (looksLikeDivision(strokes)) return "÷";
        float[][] ink = normalize(strokes, 12);
        if (ink.length < 5) return "";
        char best='?'; double score=Double.POSITIVE_INFINITY;
        for (Glyph glyph : GLYPHS) {
            double d=cloudDistance(ink,normalizeTemplate(glyph.strokes,12));
            if(d<score){score=d;best=glyph.value;}
        }
        // Coordinates are normalized to a unit square; reject stray marks, not close variants.
        return score > 0.25 ? "?" : String.valueOf(best);
    }

    private static List<List<List<int[]>>> cluster(List<List<int[]>> strokes) {
        List<List<List<int[]>>> groups=new ArrayList<>();
        for(List<int[]> stroke:strokes){
            if(stroke==null||stroke.size()<2)continue;
            if(isTiny(stroke)){ groups.add(new ArrayList<>(List.of(stroke))); continue; }
            List<List<int[]>> group=new ArrayList<>();group.add(stroke);
            boolean merged;
            do{
                merged=false;
                for(int i=0;i<groups.size();i++){
                    List<List<int[]>> old=groups.get(i);
                    if(isTiny(old.get(0)))continue;
                    if(near(group,old)){group.addAll(old);groups.remove(i);merged=true;break;}
                }
            }while(merged);
            groups.add(group);
        }
        return groups;
    }
    private static boolean looksLikeDivision(List<List<int[]>> strokes) {
        if (strokes.size() != 3) return false;
        int barIndex = -1;
        Box bar = null;
        for (int i = 0; i < strokes.size(); i++) {
            Box candidate = box(List.of(strokes.get(i)));
            if (candidate.width() >= 14 && candidate.width() > candidate.height() * 2.5) {
                barIndex = i;
                bar = candidate;
                break;
            }
        }
        if (barIndex < 0) return false;
        double cx = (bar.minX + bar.maxX) * 0.5, cy = (bar.minY + bar.maxY) * 0.5;
        double tolerance = Math.max(6, bar.width() * 0.28);
        boolean upperDot = false, lowerDot = false;
        for (int i = 0; i < strokes.size(); i++) {
            if (i == barIndex) continue;
            Box dot = box(List.of(strokes.get(i)));
            if (dot.width() > Math.max(7, bar.width() * 0.25) || dot.height() > Math.max(7, bar.width() * 0.25)) return false;
            double dx = Math.abs((dot.minX + dot.maxX) * 0.5 - cx);
            double dy = (dot.minY + dot.maxY) * 0.5 - cy;
            if (dx > tolerance || Math.abs(dy) < 2 || Math.abs(dy) > bar.width() * 0.8) return false;
            if (dy < 0) upperDot = true; else lowerDot = true;
        }
        return upperDot && lowerDot;
    }

    /** Joins the bar and the two detached dots of a handwritten division sign. */
    private static void mergeDivisionSigns(List<List<List<int[]>>> groups) {
        for (int i = 0; i < groups.size(); i++) {
            List<List<int[]>> bar = groups.get(i);
            if (isTinyGroup(bar)) continue;
            Box line = box(bar);
            if (line.width() < 14 || line.width() < line.height() * 2.5) continue;
            int above = -1, below = -1;
            double aboveGap = Double.POSITIVE_INFINITY, belowGap = Double.POSITIVE_INFINITY;
            double centerX = (line.minX + line.maxX) * 0.5;
            double centerY = (line.minY + line.maxY) * 0.5;
            double xTolerance = Math.max(6, line.width() * 0.28);
            double yLimit = Math.max(10, line.width() * 0.75);
            for (int j = 0; j < groups.size(); j++) {
                if (j == i || !isTinyGroup(groups.get(j))) continue;
                Box dot = box(groups.get(j));
                double dx = Math.abs((dot.minX + dot.maxX) * 0.5 - centerX);
                double dy = (dot.minY + dot.maxY) * 0.5 - centerY;
                if (dx > xTolerance || Math.abs(dy) < 2 || Math.abs(dy) > yLimit) continue;
                if (dy < 0 && Math.abs(dy) < aboveGap) { above = j; aboveGap = Math.abs(dy); }
                if (dy > 0 && Math.abs(dy) < belowGap) { below = j; belowGap = Math.abs(dy); }
            }
            if (above < 0 || below < 0 || Math.abs(aboveGap - belowGap) > Math.max(7, line.width() * 0.35)) continue;
            bar.addAll(groups.get(above));
            bar.addAll(groups.get(below));
            int high = Math.max(above, below), low = Math.min(above, below);
            groups.remove(high);
            groups.remove(low);
            if (low < i) i--;
        }
    }

    /** Tiny isolated marks are decimal separators, not miniature zeroes or ones. */
    private static String tinyPunctuation(List<List<int[]>> strokes) {
        if (strokes.isEmpty()) return null;
        Box b = box(strokes);
        if (b.width() >= 7 || b.height() >= 7) return null;
        for (List<int[]> stroke : strokes) {
            if (stroke.size() >= 2) {
                int[] first = stroke.get(0), last = stroke.get(stroke.size() - 1);
                if (last[1] - first[1] >= 2 && b.height() > b.width() * 1.35) return ",";
            }
        }
        return ".";
    }

    private static boolean near(List<List<int[]>> a,List<List<int[]>> b){
        Box x=box(a),y=box(b);
        double overlapX=Math.max(0,Math.min(x.maxX,y.maxX)-Math.max(x.minX,y.minX));
        double overlapY=Math.max(0,Math.min(x.maxY,y.maxY)-Math.max(x.minY,y.minY));
        double minW=Math.min(x.width(),y.width()), minH=Math.min(x.height(),y.height());
        double gapX=Math.max(0,Math.max(x.minX-y.maxX,y.minX-x.maxX));
        double gapY=Math.max(0,Math.max(x.minY-y.maxY,y.minY-x.maxY));
        boolean intersects=gapX==0&&gapY==0;
        boolean cross=intersects||(overlapX>Math.max(5,minW*.25)&&overlapY>Math.max(5,minH*.25));
        boolean stacked=overlapX>Math.max(8,minW*.55)&&gapY<Math.max(12,Math.max(x.width(),y.width())*.45);
        boolean dotBesideBar=(isTiny(a.get(0))||isTiny(b.get(0)))&&gapX<14&&gapY<20;
        return cross||stacked||dotBesideBar;
    }
    private static boolean isTiny(List<int[]> s){Box b=box(List.of(s));return b.width()<7&&b.height()<7;}
    private static boolean isTinyGroup(List<List<int[]>> strokes){Box b=box(strokes);return b.width()<7&&b.height()<7;}
    private static double centerX(List<List<int[]>> s){Box b=box(s);return (b.minX+b.maxX)/2.0;}
    private static Box box(List<List<int[]>> strokes){int minX=Integer.MAX_VALUE,minY=minX,maxX=Integer.MIN_VALUE,maxY=maxX;for(List<int[]> s:strokes)for(int[]p:s){minX=Math.min(minX,p[0]);maxX=Math.max(maxX,p[0]);minY=Math.min(minY,p[1]);maxY=Math.max(maxY,p[1]);}return new Box(minX,minY,maxX,maxY);}

    private static float[][] normalize(List<List<int[]>> strokes,int pointsPerStroke){
        List<float[]> raw=new ArrayList<>();
        for(List<int[]> stroke:strokes){
            List<float[]> line=new ArrayList<>();for(int[]p:stroke){float x=p[0],y=p[1];if(line.isEmpty()||line.get(line.size()-1)[0]!=x||line.get(line.size()-1)[1]!=y)line.add(new float[]{x,y});}
            if(line.size()<2)continue;
            float[] lengths=new float[line.size()];float total=0;
            for(int i=1;i<line.size();i++){float dx=line.get(i)[0]-line.get(i-1)[0],dy=line.get(i)[1]-line.get(i-1)[1];total+=(float)Math.hypot(dx,dy);lengths[i]=total;}
            if(total==0)continue;
            for(int k=0;k<pointsPerStroke;k++){
                float target=total*k/(pointsPerStroke-1),x=line.get(line.size()-1)[0],y=line.get(line.size()-1)[1];
                for(int i=1;i<line.size();i++)if(lengths[i]>=target){float span=lengths[i]-lengths[i-1],t=span==0?0:(target-lengths[i-1])/span;x=line.get(i-1)[0]+(line.get(i)[0]-line.get(i-1)[0])*t;y=line.get(i-1)[1]+(line.get(i)[1]-line.get(i-1)[1])*t;break;}
                raw.add(new float[]{x,y});
            }
        }
        if(raw.isEmpty())return new float[0][2];
        float minX=Float.MAX_VALUE,minY=minX,maxX=-Float.MAX_VALUE,maxY=maxX;
        for(float[]p:raw){minX=Math.min(minX,p[0]);maxX=Math.max(maxX,p[0]);minY=Math.min(minY,p[1]);maxY=Math.max(maxY,p[1]);}
        float scale=1f/Math.max(1f,Math.max(maxX-minX,maxY-minY));float midX=(minX+maxX)/2f,midY=(minY+maxY)/2f;
        float[][] out=new float[raw.size()][2];for(int i=0;i<raw.size();i++){out[i][0]=(raw.get(i)[0]-midX)*scale;out[i][1]=(raw.get(i)[1]-midY)*scale;}return out;
    }
    private static float[][] normalizeTemplate(List<float[][]> strokes,int pointsPerStroke){
        List<float[]> raw=new ArrayList<>();
        for(float[][] line:strokes){
            if(line.length<2)continue;
            float[] lengths=new float[line.length];float total=0;
            for(int i=1;i<line.length;i++){float dx=line[i][0]-line[i-1][0],dy=line[i][1]-line[i-1][1];total+=(float)Math.hypot(dx,dy);lengths[i]=total;}
            if(total==0)continue;
            for(int k=0;k<pointsPerStroke;k++){
                float target=total*k/(pointsPerStroke-1),x=line[line.length-1][0],y=line[line.length-1][1];
                for(int i=1;i<line.length;i++)if(lengths[i]>=target){float span=lengths[i]-lengths[i-1],t=span==0?0:(target-lengths[i-1])/span;x=line[i-1][0]+(line[i][0]-line[i-1][0])*t;y=line[i-1][1]+(line[i][1]-line[i-1][1])*t;break;}
                raw.add(new float[]{x,y});
            }
        }
        if(raw.isEmpty())return new float[0][2];
        float minX=Float.MAX_VALUE,minY=minX,maxX=-Float.MAX_VALUE,maxY=maxX;
        for(float[]p:raw){minX=Math.min(minX,p[0]);maxX=Math.max(maxX,p[0]);minY=Math.min(minY,p[1]);maxY=Math.max(maxY,p[1]);}
        float scale=1f/Math.max(.001f,Math.max(maxX-minX,maxY-minY)),midX=(minX+maxX)/2f,midY=(minY+maxY)/2f;
        float[][] out=new float[raw.size()][2];for(int i=0;i<raw.size();i++){out[i][0]=(raw.get(i)[0]-midX)*scale;out[i][1]=(raw.get(i)[1]-midY)*scale;}return out;
    }
    private static double cloudDistance(float[][] a,float[][] b){return (directed(a,b)+directed(b,a))*.5;}
    private static double directed(float[][]a,float[][]b){double sum=0;for(float[]p:a){double best=Double.POSITIVE_INFINITY;for(float[]q:b){double dx=p[0]-q[0],dy=p[1]-q[1],d=dx*dx+dy*dy;if(d<best)best=d;}sum+=best;}return Math.sqrt(sum/a.length);}

    private static List<Glyph> templates(){
        List<Glyph> g=new ArrayList<>();
        add(g,'0',path(.50f,.05f,.78f,.13f,.93f,.38f,.91f,.69f,.73f,.91f,.48f,.96f,.22f,.87f,.08f,.61f,.09f,.31f,.28f,.09f,.50f,.05f));
        add(g,'1',path(.37f,.24f,.54f,.06f,.55f,.94f));add(g,'1',path(.45f,.08f,.50f,.94f));
        add(g,'2',path(.11f,.21f,.25f,.07f,.65f,.06f,.88f,.23f,.82f,.42f,.13f,.79f,.13f,.94f,.90f,.94f));
        add(g,'3',path(.12f,.13f,.70f,.08f,.88f,.24f,.53f,.48f,.76f,.50f,.88f,.70f,.75f,.90f,.14f,.91f));
        add(g,'4',path(.68f,.95f,.67f,.06f,.10f,.63f,.91f,.63f));add(g,'4',path(.18f,.58f,.70f,.08f,.70f,.95f));
        add(g,'5',path(.87f,.08f,.15f,.08f,.13f,.44f,.67f,.43f,.87f,.60f,.80f,.83f,.61f,.94f,.13f,.91f));
        add(g,'6',path(.81f,.08f,.43f,.12f,.16f,.41f,.12f,.72f,.30f,.92f,.69f,.93f,.86f,.75f,.78f,.55f,.57f,.48f,.28f,.58f));
        add(g,'7',path(.10f,.08f,.92f,.08f,.42f,.95f));
        add(g,'8',path(.50f,.50f,.25f,.45f,.18f,.27f,.30f,.09f,.51f,.07f,.74f,.15f,.81f,.32f,.68f,.48f,.50f,.50f,.27f,.55f,.18f,.73f,.31f,.92f,.52f,.94f,.74f,.86f,.82f,.68f,.69f,.53f,.50f,.50f));
        add(g,'9',path(.73f,.53f,.42f,.47f,.20f,.29f,.28f,.10f,.53f,.07f,.78f,.21f,.84f,.46f,.75f,.72f,.50f,.92f,.23f,.94f));
        add(g,'+',paths(path(.08f,.50f,.92f,.50f),path(.50f,.08f,.50f,.92f)));
        add(g,'-',path(.10f,.50f,.90f,.50f));
        add(g,'\u00D7',paths(path(.13f,.13f,.87f,.87f),path(.87f,.13f,.13f,.87f)));
        add(g,'\u00F7',paths(path(.10f,.50f,.90f,.50f),path(.50f,.13f,.54f,.16f,.50f,.19f),path(.50f,.81f,.54f,.84f,.50f,.87f)));
        add(g,'/',path(.15f,.88f,.85f,.12f));
        add(g,'.',path(.45f,.82f,.50f,.77f,.55f,.82f,.50f,.87f,.45f,.82f));
        add(g,',',path(.52f,.70f,.52f,.80f,.46f,.92f));
        add(g,'=',paths(path(.10f,.36f,.90f,.36f),path(.10f,.64f,.90f,.64f)));
        return g;
    }
    private static float[][] path(float...xy){float[][]p=new float[xy.length/2][2];for(int i=0;i<p.length;i++){p[i][0]=xy[i*2];p[i][1]=xy[i*2+1];}return p;}
    @SafeVarargs private static List<float[][]> paths(float[][]...p){List<float[][]>out=new ArrayList<>();for(float[][]s:p)out.add(s);return out;}
    private static void add(List<Glyph>g,char c,float[][]p){g.add(new Glyph(c,java.util.Collections.singletonList(p)));}
    private static void add(List<Glyph>g,char c,List<float[][]>p){g.add(new Glyph(c,p));}
    private static final class Glyph {final char value;final List<float[][]> strokes;Glyph(char value,List<float[][]> strokes){this.value=value;this.strokes=strokes;}}
    private static final class Box {final double minX,minY,maxX,maxY;Box(double minX,double minY,double maxX,double maxY){this.minX=minX;this.minY=minY;this.maxX=maxX;this.maxY=maxY;}double width(){return Math.max(1,maxX-minX);}double height(){return Math.max(1,maxY-minY);}}
}
