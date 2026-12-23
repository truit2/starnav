package com.starnav.client.screen;

import com.starnav.journal.JournalData;
import com.starnav.client.ocr.GestureRecognizer;
import com.starnav.network.JournalSavePayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

/** Handwritten arithmetic notebook. Each finished pen gesture is classified as one symbol. */
public final class JournalScreen extends Screen {
    private final InteractionHand hand;
    private final List<String> pages;
    private final boolean readOnly;
    private final List<int[]> stroke = new ArrayList<>();
    private final List<List<int[]>> pendingStrokes = new ArrayList<>();
    private int page;
    private boolean drawing, help;
    private long lastStrokeAt;
    private String flash = "";
    private long flashUntil;
    private static final int LEFT=32, TOP=46, RIGHT=310, BOTTOM=170;
    public JournalScreen(InteractionHand hand, JournalData data) {
        super(Component.translatable("screen.starnav.journal")); this.hand=hand;
        this.pages=new ArrayList<>(data == null ? JournalData.EMPTY.pages() : data.pages());
        if (pages.isEmpty()) pages.add("");
        // Legacy long journals remain readable and are never sent as invalid saves.
        this.readOnly = !new JournalData(pages).isWithinSaveLimits();
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float delta) {
        // Deliberately bypass the vanilla UI blur for this screen.
    }
    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        // Keep the world sharp; Screen.renderBackground applies the full-screen blur shader.
        g.fill(0,0,width,height,0x55000000);
        if (!drawing && !pendingStrokes.isEmpty() && System.currentTimeMillis()-lastStrokeAt > 900) {
            String wholeLine = GestureRecognizer.recognizeEquation(pendingStrokes);
            pendingStrokes.clear();
            if (!wholeLine.isEmpty()) {
                if (wholeLine.length() <= JournalData.MAX_PAGE_LENGTH - pages.get(page).length()) {
                    pages.set(page, pages.get(page) + wholeLine);
                    flash = wholeLine;
                } else {
                    flash = "Лимит: " + JournalData.MAX_PAGE_LENGTH;
                }
                flashUntil = System.currentTimeMillis() + 1000;
            }
        }
        int cx=width/2, x=cx-165, y=height/2-105;
        g.fill(x,y,x+330,y+220,0xff493522); g.fill(x+4,y+4,x+326,y+216,0xffe8d8ae);
        g.drawCenteredString(font, Component.translatable("screen.starnav.journal"),cx,y+12,0xff382516);
        g.drawString(font,"‹",x+12,y+30,0xff382516); g.drawString(font,"›",x+301,y+30,0xff382516);
        g.drawCenteredString(font,(page+1)+" / "+pages.size(),cx,y+30,0xff382516);
        g.drawString(font,"+",x+164,y+30,0xff382516); g.drawString(font,"?",x+218,y+30,0xff382516); g.drawString(font,"×",x+272,y+30,0xff8d3023);
        g.fill(x+18,y+52,x+312,y+160,0xfff4ebd0);
        if(help){
            String[] lines={"Рисуйте целое выражение подряд в строке.","Мышь можно отпускать между знаками; не ждите между ними.","После паузы около секунды распознаётся вся строка.","Пишите крупно, печатными цифрами 0–9, прямо.","+ — крест через центр; − — горизонталь; × — диагонали.","÷ — две точки с чертой; / — дробная черта.",
                    "Точка или запятая между цифрами — дробная часть.","Распознавание приблизительное; ПКМ по листу стирает."};
            for(int i=0;i<lines.length;i++) g.drawString(font,lines[i],x+24,y+58+i*13,0xff382516);
        } else {
            String exp=pages.get(page);
            g.drawString(font,exp.isEmpty()?"Нарисуйте выражение ниже":exp,x+27,y+65,0xff382516);
            String result=evaluate(exp);
            g.drawString(font,result.isEmpty()?"":"= "+result,x+27,y+91,0xff254833);
            long now=System.currentTimeMillis();
            if(now<flashUntil) g.drawString(font,flash,cx+85,y+65,0xffffc83d);
            for(List<int[]> path:pendingStrokes) for(int[] p:path) g.fill(p[0]-2,p[1]-2,p[0]+3,p[1]+3,0xff322316);
            for(int[] p:stroke) g.fill(p[0]-2,p[1]-2,p[0]+3,p[1]+3,0xff322316);
            g.drawString(font,readOnly?"Длинная старая запись: только чтение":"Рисуйте всё уравнение; пауза ~1 с запускает распознавание",x+18,y+174,0xff5d4b37);
            g.drawString(font,"[ + ] страница   [ ? ] подсказка   [ × ] очистить",x+18,y+192,0xff5d4b37);
        }
        super.render(g,mx,my,delta);
    }
    @Override public boolean mouseClicked(double mx,double my,int button) {
        int x=width/2-165,y=height/2-105;
        if(button==0 && my>=y+25 && my<y+48){
            if(mx<x+45) page=Math.max(0,page-1);
            else if(mx>x+285) page=Math.min(pages.size()-1,page+1);
            else if(mx>x+145&&mx<x+190&&!readOnly&&pages.size()<JournalData.MAX_PAGES){pages.add("");page=pages.size()-1;}
            else if(mx>x+200&&mx<x+250) help=!help;
            else if(mx>x+250&&mx<x+290&&!readOnly) pages.set(page,"");
            return true;
        }
        if(button==1 && !readOnly && !help && inCanvas(mx,my)){pages.set(page,"");return true;}
        if(button==0 && !readOnly && !help && inCanvas(mx,my)){drawing=true;stroke.clear();stroke.add(new int[]{(int)mx,(int)my});return true;}
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){if(drawing){stroke.add(new int[]{(int)mx,(int)my});return true;}return super.mouseDragged(mx,my,button,dx,dy);}
    @Override public boolean mouseReleased(double mx,double my,int button){if(drawing){drawing=false;if(stroke.size()>1)pendingStrokes.add(new ArrayList<>(stroke));stroke.clear();lastStrokeAt=System.currentTimeMillis();return true;}return super.mouseReleased(mx,my,button);}
    private boolean inCanvas(double x,double y){int cx=width/2,cy=height/2;return x>cx-145&&x<cx+145&&y>cy-53&&y<cy+55;}
    private static String evaluate(String s) {
        try {
            int eq=s.indexOf('=');
            String left=eq<0?s:s.substring(0,eq);
            Parser p=new Parser(left); double value=p.expression();
            if(!p.end()||!Double.isFinite(value)) return "";
            String formatted=String.format(java.util.Locale.ROOT,"%.6f",value).replaceAll("0+$","").replaceAll("[.]$","");
            if(eq>=0 && eq+1<s.length()) {
                Parser rhs=new Parser(s.substring(eq+1)); double written=rhs.expression();
                if(rhs.end() && Double.isFinite(written)) return Math.abs(value-written)<1e-6 ? formatted+" ✓" : formatted+" (в записи: "+s.substring(eq+1)+")";
            }
            return formatted;
        } catch(Exception e) { return ""; }
    }
    private static final class Parser {final String s;int i;Parser(String s){this.s=s;}boolean end(){return i==s.length();}double expression(){double n=term();while(i<s.length()){char c=s.charAt(i);if(c!='+'&&c!='-')break;i++;double b=term();n=c=='+'?n+b:n-b;}return n;}double term(){double n=factor();while(i<s.length()){char c=s.charAt(i);if(c!='×'&&c!='*'&&c!='÷'&&c!='/')break;i++;double b=factor();n=(c=='×'||c=='*')?n*b:n/b;}return n;}double factor(){int start=i;if(i<s.length()&&(s.charAt(i)=='-'||s.charAt(i)=='+'))i++;while(i<s.length()&&(Character.isDigit(s.charAt(i))||s.charAt(i)=='.'||s.charAt(i)==','))i++;if(start==i)throw new IllegalArgumentException();return Double.parseDouble(s.substring(start,i).replace(',','.'));}}
    @Override public void onClose(){if(!readOnly)PacketDistributor.sendToServer(new JournalSavePayload(hand==InteractionHand.MAIN_HAND,new JournalData(pages)));super.onClose();}
    @Override public boolean isPauseScreen(){return false;}
}
