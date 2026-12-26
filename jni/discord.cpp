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
/** Vrai si la liste d'amis est à relire. */
bool amisChanges = false;

std::string texte(JNIEnv *e, jbyteArray a) {
    std::string s(e->GetArrayLength(a), '\0');
    e->GetByteArrayRegion(a, 0, s.size(), reinterpret_cast<jbyte *>(&s[0]));
    return s;
}

void noter(const char *quoi, const discordpp::ClientResult &r) {
    if (!r.Successful()) __android_log_print(ANDROID_LOG_WARN, "Accueil", "Discord, %s : %s", quoi, r.Error().c_str());
}

/** Une ligne par ami, une tabulation entre les champs : un nom ne doit contenir ni l'un ni l'autre. */
std::string propre(std::string s) {
    for (char &c : s) if (static_cast<unsigned char>(c) < ' ') c = ' ';
    return s;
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
        if (etat == PRETE) amisChanges = true;
    });
    // Appelés à chaque ami qui change, souvent par rafales : on note seulement qu'il faut relire.
    client->SetRelationshipGroupsUpdatedCallback([](uint64_t) { amisChanges = true; });
    client->SetRelationshipCreatedCallback([](uint64_t, bool) { amisChanges = true; });
    client->SetRelationshipDeletedCallback([](uint64_t, bool) { amisChanges = true; });
    client->SetUserUpdatedCallback([](uint64_t) { amisChanges = true; });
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

/** Ne montre plus rien, sans se déconnecter. */
extern "C" JNIEXPORT void JNICALL Java_fr_alexisdechiara_accueil_Discord_effacer(JNIEnv *, jclass) {
    if (client) client->ClearRichPresence();
}

/** Les amis Discord, ou null si rien n'a changé depuis le dernier appel. */
extern "C" JNIEXPORT jbyteArray JNICALL Java_fr_alexisdechiara_accueil_Discord_amis(JNIEnv *e, jclass) {
    if (!client || etat != PRETE || !amisChanges) return nullptr;
    amisChanges = false;
    using Photo = discordpp::UserHandle::AvatarType;
    std::string s;
    for (const auto &r : client->GetRelationships()) {
        if (r.DiscordRelationshipType() != discordpp::RelationshipType::Friend) continue;
        auto u = r.User();
        if (!u) continue;
        s += std::to_string(u->Id()) + '\t' + std::to_string(static_cast<int>(u->Status())) + '\t' + propre(u->AvatarUrl(Photo::Png, Photo::Png)) + '\t' + propre(u->Username()) + '\t';
        // Le SDK ne montre que l'activité de notre application : un ami qui utilise aussi Night Owl.
        if (auto a = u->GameActivity()) {
            s += propre(a->Name());
            if (auto d = a->Details(); d && !d->empty()) s += " · " + propre(*d);
        }
        s += '\t' + propre(u->DisplayName()) + '\n';
    }
    jbyteArray a = e->NewByteArray(static_cast<jsize>(s.size()));
    if (a) e->SetByteArrayRegion(a, 0, static_cast<jsize>(s.size()), reinterpret_cast<const jbyte *>(s.data()));
    return a;
}

extern "C" JNIEXPORT void JNICALL Java_fr_alexisdechiara_accueil_Discord_quitter(JNIEnv *, jclass) {
    if (!client) return;
    client->ClearRichPresence();
    client->Disconnect();
    discordpp::RunCallbacks();
    client.reset();
    etat = FERMEE;
    amisChanges = false;
}

extern "C" JNIEXPORT jint JNICALL Java_fr_alexisdechiara_accueil_Discord_pomper(JNIEnv *, jclass) {
    discordpp::RunCallbacks();
    return etat;
}
