# Waifu Engine (Android)

Application Android native (Kotlin, Jetpack Compose, Material 3, Room) réécrite à partir du projet **Waifu Recommendation Engine**.

## Fonctionnalités portées
- **Moteur hybride de recommandation hors-ligne (`com.example.engine`)** :
  - Extraction et normalisation de traits (FR/EN, suppression d'accents, alias) et extraction automatique par mots-clés depuis la description.
  - Embeddings déterministes `HashingEmbedder` (384 dimensions, mots + trigrammes CRC32, normalisés L2).
  - Similarité de traits par **Dice pondéré** (`inconnu ≠ différent`) et cosinus sémantique.
  - Rejeu du **journal d'événements** (`favorite_added`, `favorite_removed`, `rating_created`, `rating_updated`, `feedback_changed`, `not_interested`).
  - Apprentissage bayésien des poids de traits (0 à 3, 1 = neutre) avec confiance distincte et surcharges manuelles.
  - Score hybride `S = 0.35·C + 0.20·E + 0.30·P + 0.15·D` avec renormalisation si une composante est inconnue.
  - Seuil dynamique (55 % débutant → 82 % avancé, plancher 40 %), anti-insistance (`NOT_INTERESTED_BLOCK = 0.85`).
  - Mix d'exploration adaptatif (**40 % Très proche / 35 % Découverte voisine / 25 % Exploration**), diversification **MMR** (`λ = 0.7`) et explications lisibles en français.
  - Regroupement glouton des favoris en groupes de goûts (`taste_groups`).
- **Persistance locale Room SQLite (`com.example.data`)** :
  - Catalogue préchargé avec les 30 personnages originaux de démonstration (`SeedData.kt`).
  - Ajout de personnages personnalisés avec extraction automatique des traits.
  - Historique des recommandations, préférences utilisateur et journal d'événements persistants.
- **Écrans Jetpack Compose Material 3 (`com.example.ui`)** :
  - **Bienvenue** : connexion locale par pseudo (mode hors-ligne) + espace réservé Discord/Supabase.
  - **Pour toi** : bannière de seuil dynamique et maturité, cartes explicables, détail des scores `C/E/P/D`, rafraîchissement sans doublon.
  - **Catalogue** : recherche en direct, filtres par archétype, notation 1–10, favoris, dislike, bouton d'ajout.
  - **Favoris** : liste alphabétique avec notation rapide et retrait.
  - **Profil** : statistiques, barre de maturité, mix d'exploration, ajustement manuel des poids de traits, groupes de goûts et historique.
  - Navigation adaptative (`NavigationBar` sur téléphone, `NavigationRail` sur écran large) et bascule thème sombre/clair.

## Éléments simulés / TODO
- **Authentification Discord & synchronisation Supabase** : non configurées dans la version autonome hors-ligne (remplacées par une session locale persistante). Voir `.env.example` et le commentaire `TODO` dans `WaifuRepository.kt`.
- **Ranking supervisé (LightGBM / scikit-learn)** et **modèles `sentence-transformers`** : omis sur mobile (utilisation du score pondéré `C/E/P/D` et du `HashingEmbedder` local).
