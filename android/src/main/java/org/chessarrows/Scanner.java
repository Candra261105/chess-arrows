package org.chessarrows;

import ai.onnxruntime.*;
import android.content.Context;
import android.graphics.Bitmap;
import java.io.*;
import java.nio.FloatBuffer;
import java.util.*;
import org.json.*;

final class Scanner {
    static { System.loadLibrary("arrows"); }
    private static native String rank(String fen);

    static String[] scan(Context context, Bitmap board, boolean flipped, boolean black) throws Exception {
        // Same BGR, NCHW normalization as the training pipeline.
        int n = 48*48;
        int[] pixels = new int[384*384];
        Bitmap scaled = Bitmap.createScaledBitmap(board,384,384,true);
        scaled.getPixels(pixels,0,384,0,0,384,384);
        if (scaled != board) scaled.recycle();
        float[] input = new float[64*3*n];
        for (int i=0; i<64; i++) {
            int origin = (i/8)*48*384 + (i%8)*48;
            for (int j=0; j<n; j++) {
                int color = pixels[origin+(j/48)*384+j%48];
                for (int c=0; c<3; c++) input[(i*3+c)*n+j] = ((color >>> (8*c))&255)/255f;
            }
        }
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        try (InputStream file = context.getAssets().open("pieces.onnx");
             OrtSession.SessionOptions opts = new OrtSession.SessionOptions()) {
            opts.setIntraOpNumThreads(2);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int len; (len=file.read(buffer))!=-1;) bytes.write(buffer,0,len);
            try (OrtSession session = env.createSession(bytes.toByteArray(),opts);
                 OnnxTensor tensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(input), new long[]{64,3,48,48});
                 OrtSession.Result result = session.run(Collections.singletonMap("squares",tensor))) {
                String fen = position((float[][])result.get(0).getValue(),flipped,black);
                JSONObject response = new JSONObject(rank(fen));
                JSONArray top = response.optJSONArray("top");
                if (top == null) throw new IOException("Check turn and frame");
                if (top.length()==0) throw new IOException(response.getString("state"));
                String[] moves = new String[top.length()];
                for(int i=0;i<moves.length;i++) moves[i]=top.getJSONObject(i).getString("uci");
                return moves;
            }
        }
    }

    static String position(float[][] logits, boolean flipped, boolean black) throws IOException {
        StringBuilder fen = new StringBuilder();
        for (int i=0; i<64; i++) {
            float[] row=logits[flipped?63-i:i];
            int best=0;
            for(int j=1;j<row.length;j++) if(row[j]>row[best]) best=j;
            double sum=0;
            for(float logit:row) sum+=Math.exp(logit-row[best]);
            if(!(1/sum>=.70)) throw new IOException("Unclear board · reframe");
            if(i>0 && i%8==0) fen.append('/');
            char piece="1PNBRQKpnbrqk".charAt(best);
            int last=fen.length()-1;
            if(piece=='1' && last>=0 && Character.isDigit(fen.charAt(last)))
                fen.setCharAt(last,(char)(fen.charAt(last)+1));
            else fen.append(piece);
        }
        return fen+(black?" b":" w")+" - - 0 1";
    }
}
