package fr.alexisdechiara.accueil;

import android.app.Application;
import android.content.Context;
import android.icu.text.ListFormatter;
import android.icu.text.SimpleDateFormat;
import android.text.format.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * Every text shown on screen, in the language Android picked among res/values-*. English is the fallback.
 * Texts are read when they are displayed, never stored in static fields: the language can change while the app runs.
 */
public final class Mots extends Application {
    private static Context contexte;

    @Override public void onCreate() { super.onCreate(); contexte = this; }

    static String de(int id) { return contexte.getString(id); }
    static String de(int id, Object... a) { return contexte.getString(id, a); }
    static String nombre(int id, int n, Object... a) { return contexte.getResources().getQuantityString(id, n, a); }
    static String[] liste(int id) { return contexte.getResources().getStringArray(id); }

    /** The language of the texts really displayed, which is not the tablet's when that one is not translated. */
    static String langue() { return de(R.string.langue); }

    /** The tablet's region when its language is translated, so that dates and texts always match. */
    static Locale locale() {
        Locale l = contexte.getResources().getConfiguration().getLocales().get(0);
        String s = langue();
        return l.toLanguageTag().split("-")[0].equals(s) ? l : Locale.forLanguageTag(s);
    }

    /** Wikidata languages, best first. Simplified Chinese is spread over several codes. */
    static List<String> wikidata() {
        LinkedHashSet<String> l = new LinkedHashSet<>();
        if (langue().equals("zh")) { l.add("zh-hans"); l.add("zh-cn"); }
        l.add(langue());
        if (!langue().equals("fr")) l.add("en");
        return new ArrayList<>(l);
    }

    /** "a, b and c". */
    static String enumerer(Collection<String> l) { return ListFormatter.getInstance(locale()).format(l); }

    static String majuscule(String s) { return s.isEmpty() ? s : s.substring(0, s.offsetByCodePoints(0, 1)).toUpperCase(locale()) + s.substring(s.offsetByCodePoints(0, 1)); }

    private static String selon(String modele, Date d) { return new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale(), modele), locale()).format(d); }

    /** "Saturday 26 December", in the order each language uses. */
    static String date(Date d) { return majuscule(selon("EEEEdMMMM", d)); }

    /** "26 December". */
    static String jourMois(long t) { return selon("dMMMM", new Date(t)); }

    /** Day of the week, 0 for Monday. */
    static String jour(int i, boolean court) {
        Calendar c = Calendar.getInstance();
        c.set(2024, Calendar.JANUARY, 1 + i, 12, 0); // a Monday
        String s = new SimpleDateFormat(court ? "EEE" : "EEEE", locale()).format(c.getTime());
        return court ? majuscule(s.replace(".", "")) : s;
    }

    /** The time inside a sentence, with AM or PM when the tablet uses twelve hours. */
    static String heure(long t) {
        return new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale(), DateFormat.is24HourFormat(contexte) ? "Hm" : "hm"), locale()).format(new Date(t));
    }

    /** The big clocks, without AM or PM. */
    static String grandeHeure() { return new SimpleDateFormat(DateFormat.is24HourFormat(contexte) ? "HH:mm" : "h:mm", locale()).format(new Date()); }

    static String jourEtHeure(long t) { return new SimpleDateFormat("EEEE", locale()).format(new Date(t)) + " " + heure(t); }

    /** "6 PM", "18:00" or "18 h". */
    static String heureRonde(int h) {
        if (h == 0) return de(R.string.minuit);
        if (DateFormat.is24HourFormat(contexte)) return de(R.string.heure_ronde, h);
        Calendar c = Calendar.getInstance();
        c.set(2024, Calendar.JANUARY, 1, h, 0);
        return selon("ha", c.getTime());
    }

    /** "45 min", "2 h" or "1 h 30". */
    static String duree(int m) {
        return m < 60 ? de(R.string.duree_min, m) : m % 60 == 0 ? de(R.string.duree_h, m / 60) : de(R.string.duree_h_min, m / 60, m % 60);
    }
}
