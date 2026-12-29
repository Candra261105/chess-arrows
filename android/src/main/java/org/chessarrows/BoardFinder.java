package org.chessarrows;

import java.nio.ByteBuffer;
import java.util.*;

/** Locate seven equally spaced internal edges per axis, then verify square colors. */
final class BoardFinder {
    private record Axis(int start, double step, double score) {}

    private static List<Axis> candidates(int[] edges, int shorter) {
        List<Integer> peaks=new ArrayList<>();
        for(int i=1;i<edges.length-1;i++)
            if(edges[i]>8 && edges[i]>edges[i-1] && edges[i]>=edges[i+1]) peaks.add(i);
        peaks.sort((a,b)->Integer.compare(edges[b],edges[a]));
        if(peaks.size()>60) peaks=peaks.subList(0,60);
        List<Axis> axes=new ArrayList<>();
        for(int a:peaks) for(int b:peaks){
            double step=(b-a)/6.0;
            if(step<Math.max(20,shorter*.04) || step*8>shorter+4) continue;
            int start=(int)Math.round(a-step);
            if(start < -2 || b+step>edges.length+2) continue;
            double score=0;
            int hits=0;
            for(int k=0;k<7;k++){
                int j=(int)Math.round(a+k*step);
                int v=Math.max(edges[j],Math.max(edges[j-1],edges[j+1]));
                if(v>8) hits++;
                score+=Math.sqrt(v);
            }
            if(hits>=6) axes.add(new Axis(Math.max(0,start),step,score));
        }
        axes.sort((a,b)->Double.compare(b.score,a.score));
        return axes.subList(0,Math.min(24,axes.size()));
    }

    private static int rgb(ByteBuffer image,int offset){
        return ((image.get(offset)&255)<<16)|((image.get(offset+1)&255)<<8)|(image.get(offset+2)&255);
    }
    private static int diff(int a,int b){
        return Math.abs((a>>16)-(b>>16))+Math.abs(((a>>8)&255)-((b>>8)&255))+Math.abs((a&255)-(b&255));
    }
    static int[] locate(ByteBuffer image,int stride,int w,int h){
        int shorter=Math.min(w,h),hop=Math.max(1,shorter/220);
        int[] xs=new int[w],ys=new int[h];
        for(int y=0;y<h;y+=hop){
            int previous=rgb(image,y*stride);
            for(int x=1;x<w;x++){
                int c=rgb(image,y*stride+x*4);
                if(diff(c,previous)>32)xs[x]++;
                previous=c;
            }
        }
        for(int x=0;x<w;x+=hop){
            int previous=rgb(image,x*4);
            for(int y=1;y<h;y++){
                int c=rgb(image,y*stride+x*4);
                if(diff(c,previous)>32)ys[y]++;
                previous=c;
            }
        }
        List<Axis> horizontal=candidates(xs,shorter),vertical=candidates(ys,shorter);
        int[] result=null;
        double best=0;
        for(Axis x:horizontal)for(Axis y:vertical){
            if(Math.abs(x.step-y.step)>1.5)continue;
            int size=Math.min(Math.min(w-x.start,h-y.start),(int)Math.round(4*(x.step+y.step)));
            int[] samples=new int[256];
            for(int i=0;i<64;i++)for(int k=0;k<4;k++){
                int px=x.start+(int)((i%8+((k&1)==0?.12:.88))*size/8);
                int py=y.start+(int)((i/8+(k<2?.12:.88))*size/8);
                samples[4*i+k]=rgb(image,py*stride+px*4);
            }
            int matches=0,contrast=0,verticalContrast=0;
            for(int i=0;i<64;i++){
                int same=i%8<6?i+2:i-2,opposite=i^1;
                for(int k=0;k<4;k++){
                    int c=samples[i*4+k];
                    if(diff(c,samples[same*4+k])<42)matches++;
                    if(diff(c,samples[opposite*4+k])>50)contrast++;
                    if(diff(c,samples[(i^8)*4+k])>50)verticalContrast++;
                }
            }
            double score=(matches+contrast)*(x.score+y.score);
            if(matches>=135 && contrast>=155 && verticalContrast>=155 && score>best){
                best=score;
                result=new int[]{x.start,y.start,size};
            }
        }
        return result;
    }
}
