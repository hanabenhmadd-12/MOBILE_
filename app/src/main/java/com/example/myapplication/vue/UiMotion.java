package com.example.myapplication.vue;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.Keyframe;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/**
 * Utilitaires d'animations fluides, élégantes et professionnelles pour toute l'application UniConnect FSS.
 */
public final class UiMotion {

    private UiMotion() { }

    /**
     * Animation d'entrée douce pour l'écran entier.
     */
    public static void animateScreen(View view) {
        if (view == null) return;
        view.setAlpha(0f);
        view.setTranslationY(30f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(450L)
                .setInterpolator(new DecelerateInterpolator(1.5f))
                .start();
    }

    /**
     * Animation en cascade séquentielle (staggered cascade) pour une liste de vues (titres, inputs, boutons).
     */
    public static void animateViewsCascade(View... views) {
        if (views == null) return;
        long startDelay = 50L;
        for (View v : views) {
            if (v != null) {
                v.setAlpha(0f);
                v.setTranslationY(20f);
                v.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(380L)
                        .setStartDelay(startDelay)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
                startDelay += 45L;
            }
        }
    }

    /**
     * Animation de transition fluide lors du changement de rôle (Étudiant <-> Enseignant).
     */
    public static void animateRoleSwitch(final View hideView, final View showView, final Runnable onAfterShow) {
        if (hideView != null && hideView.getVisibility() == View.VISIBLE) {
            hideView.animate()
                    .alpha(0f)
                    .translationY(-12f)
                    .setDuration(180L)
                    .setInterpolator(new DecelerateInterpolator())
                    .setListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            hideView.setVisibility(View.GONE);
                            hideView.setTranslationY(0f);
                            if (showView != null) {
                                revealView(showView, onAfterShow);
                            }
                        }
                    })
                    .start();
        } else if (showView != null) {
            revealView(showView, onAfterShow);
        }
    }

    private static void revealView(View showView, final Runnable onAfterShow) {
        showView.setVisibility(View.VISIBLE);
        showView.setAlpha(0f);
        showView.setTranslationY(16f);
        showView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(260L)
                .setInterpolator(new DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (onAfterShow != null) {
                            onAfterShow.run();
                        }
                    }
                })
                .start();
    }

    /**
     * Effet de pression 3D enfoncée tactile sur un bouton ou une carte au clic.
     */
    public static void animatePress(View view) {
        if (view == null) return;
        float originalZ = view.getTranslationZ();
        view.animate()
                .scaleX(0.95f)
                .scaleY(0.95f)
                .translationZ(originalZ - 6f)
                .setDuration(80L)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> view.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .translationZ(originalZ)
                        .setDuration(130L)
                        .setInterpolator(new OvershootInterpolator(1.8f))
                        .start())
                .start();
    }

    /**
     * Animation de tremblement doux en cas d'erreur ou d'omission de champ.
     */
    public static void animateShake(View view) {
        if (view == null) return;
        PropertyValuesHolder pvhTranslateX = PropertyValuesHolder.ofKeyframe(View.TRANSLATION_X,
                Keyframe.ofFloat(0f, 0),
                Keyframe.ofFloat(.10f, -16f),
                Keyframe.ofFloat(.26f, 16f),
                Keyframe.ofFloat(.42f, -12f),
                Keyframe.ofFloat(.58f, 12f),
                Keyframe.ofFloat(.74f, -6f),
                Keyframe.ofFloat(.90f, 6f),
                Keyframe.ofFloat(1f, 0f)
        );
        ObjectAnimator.ofPropertyValuesHolder(view, pvhTranslateX).setDuration(420L).start();
    }
}
