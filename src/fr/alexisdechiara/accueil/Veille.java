package fr.alexisdechiara.accueil;

import android.content.Intent;
import android.service.dreams.DreamService;

/** L'horloge comme écran de veille du système, quand la tablette est en charge. */
public final class Veille extends DreamService implements Horloge.Hote {
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(true); setFullscreen(true);
        setContentView(new Horloge(this, this));
    }

    @Override public void toucher(Titre t) {
        Intent i = new Intent(this, Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("veille", true);
        if (t != null) i.putExtra("titre", t.json().toString());
        // wakeUp et non finish : sinon le système croit l'écran inactif et relance la veille.
        wakeUp();
        startActivity(i);
    }

    @Override public void lumineux(boolean oui) { setScreenBright(oui); }
}
