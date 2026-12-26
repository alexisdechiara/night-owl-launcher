// Le lien entre Discord.java et le Social SDK de Discord. Compilé seulement si le SDK est présent (voir construire.sh).
// Tout se passe sur le fil principal : le SDK n'appelle nos fonctions que pendant RunCallbacks.
#define DISCORDPP_IMPLEMENTATION
#include "discordpp.h"
#include <android/log.h>
#include <jni.h>
#include <memory>
#include <optional>
#include <string>

using discordpp::Client;

namespace {
constexpr int FERMEE = 0, EN_COURS = 1, PRETE = 2;
std::shared_ptr<Client> client;
int etat = FERMEE;

std::string texte(JNIEnv *e, jbyteArray a) {
    std::string s(e->GetArrayLength(a), '\0');
    e->GetByteArrayRegion(a, 0, s.size(), reinterpret_cast<jbyte *>(&s[0]));
    return s;
}

void noter(const char *quoi, const discordpp::ClientResult &r) {
    if (!r.Successful()) __android_log_print(ANDROID_LOG_WARN, "Accueil", "Discord, %s : %s", quoi, r.Error().c_str());
}
}

extern "C" JNIEXPORT void JNICALL Java_fr_alexisdechiara_accueil_Discord_connecter(JNIEnv *e, jclass, jlong application, jbyteArray jeton) {
    client = std::make_shared<Client>();
    client->SetApplicationId(static_cast<uint64_t>(application));
    etat = EN_COURS;
    // Un ancien client peut encore répondre après son remplacement : on ne l'écoute plus.
    std::weak_ptr<Client> moi = client;
    client->SetStatusChangedCallback([moi](Client::Status s, Client::Error, int32_t) {
        auto c = moi.lock();
        if (!c || c != client) return;
        etat = s == Client::Status::Ready ? PRETE : s == Client::Status::Disconnected ? FERMEE : EN_COURS;
    });
    client->UpdateToken(discordpp::AuthorizationTokenType::Bearer, texte(e, jeton), [moi](discordpp::ClientResult r) {
        noter("jeton", r);
        auto c = moi.lock();
        if (!c || c != client) return;
        if (r.Successful()) c->Connect(); else etat = FERMEE;
    });
}

extern "C" JNIEXPORT void JNICALL Java_fr_alexisdechiara_accueil_Discord_publier(JNIEnv *e, jclass, jbyteArray nom, jbyteArray details, jbyteArray ligne, jbyteArray image, jbyteArray badge, jbyteArray motBadge, jint statut, jlong debut, jlong fin) {
    if (!client) return;
    std::string n = texte(e, nom), d = texte(e, details), l = texte(e, ligne), i = texte(e, image), b = texte(e, badge), m = texte(e, motBadge);
    discordpp::Activity a;
    a.SetType(discordpp::ActivityTypes::Watching);
    a.SetName(n);
    if (!d.empty()) a.SetDetails(d);
    if (!l.empty()) a.SetState(l);
    a.SetStatusDisplayType(static_cast<discordpp::StatusDisplayTypes>(statut));
    // Pas de texte sur la grande image : Discord l'ajouterait comme une ligne de plus.
    discordpp::ActivityAssets images;
    if (!i.empty()) images.SetLargeImage(i);
    if (!b.empty()) { images.SetSmallImage(b); images.SetSmallText(m); }
    a.SetAssets(images);
    if (debut > 0) {
        discordpp::ActivityTimestamps t;
        t.SetStart(static_cast<uint64_t>(debut));
        if (fin > debut) t.SetEnd(static_cast<uint64_t>(fin));
        a.SetTimestamps(t);
    }
    client->UpdateRichPresence(a, [](discordpp::ClientResult r) { noter("présence", r); });
}

extern "C" JNIEXPORT void JNICALL Java_fr_alexisdechiara_accueil_Discord_quitter(JNIEnv *, jclass) {
    if (!client) return;
    client->ClearRichPresence();
    client->Disconnect();
    discordpp::RunCallbacks();
    client.reset();
    etat = FERMEE;
}

extern "C" JNIEXPORT jint JNICALL Java_fr_alexisdechiara_accueil_Discord_pomper(JNIEnv *, jclass) {
    discordpp::RunCallbacks();
    return etat;
}
