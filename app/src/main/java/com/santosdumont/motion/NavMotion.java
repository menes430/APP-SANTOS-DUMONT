package com.santosdumont.motion;

import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Ícone da barra inferior cresce 1.0 → 1.15 → 1.0 (200ms) ao ser selecionado. A cor vem do itemIconTint. */
public final class NavMotion {
    private NavMotion() {}

    public static void animarIcone(BottomNavigationView nav, int itemId) {
        View item = nav.findViewById(itemId);
        if (item == null) return;
        View icone = item.findViewById(com.google.android.material.R.id.navigation_bar_item_icon_view);
        Motion.pop(icone != null ? icone : item, 1.15f, 200);
    }
}
