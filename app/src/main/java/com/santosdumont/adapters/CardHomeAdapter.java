package com.santosdumont.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.santosdumont.R;
import com.santosdumont.models.CardHomeModel;

import java.util.List;

public class CardHomeAdapter extends RecyclerView.Adapter<CardHomeAdapter.VH> {

    public interface OnCardClick {
        void onClick(CardHomeModel card);
    }

    private final Context ctx;
    private final List<CardHomeModel> lista;
    private final OnCardClick listener;

    public CardHomeAdapter(Context ctx, List<CardHomeModel> lista, OnCardClick listener) {
        this.ctx = ctx;
        this.lista = lista;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_card_home, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        CardHomeModel c = lista.get(position);
        h.txtTitulo.setText(c.getTitulo());
        h.txtSub.setText(c.getSubtitulo());
        h.card.setCardBackgroundColor(c.getCorFundo());

        // Limpa o icone e o tint antigos (evita bug de reciclagem)
        h.img.setImageDrawable(null);
        h.img.setImageTintList(null);

        int resId = ctx.getResources().getIdentifier(
                c.getIcone(), "drawable", ctx.getPackageName());
        if (resId != 0) h.img.setImageResource(resId);

        // Sombra/degrade suave atras do icone
        android.graphics.drawable.GradientDrawable bgIcone = new android.graphics.drawable.GradientDrawable();
        bgIcone.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bgIcone.setColors(new int[]{0x33FFFFFF, 0x00000000});
        bgIcone.setGradientType(android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT);
        bgIcone.setGradientRadius(48f);
        h.img.setBackground(bgIcone);
        h.img.setElevation(4f);

        // Modo preto e branco: tudo neutro, inclusive icones coloridos
        if (com.santosdumont.utils.ThemePrefs.isModoPretoBranco(ctx)) {
            h.img.setImageTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
        } else if ("instagram".equals(c.getIcone())) {
            h.img.setImageTintList(null);
        } else {
            h.img.setImageTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(c);
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        MaterialCardView card;
        ImageView img;
        TextView txtTitulo, txtSub;

        VH(@NonNull View v) {
            super(v);
            card = v.findViewById(R.id.cardItemHome);
            img = v.findViewById(R.id.imgIconeCard);
            txtTitulo = v.findViewById(R.id.txtTituloCard);
            txtSub = v.findViewById(R.id.txtSubtituloCard);
        }
    }
}