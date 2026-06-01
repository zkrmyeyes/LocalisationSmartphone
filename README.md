# TP 11 — Localisation d'un smartphone et envoi des coordonnées vers un serveur distant

> **Cours :** Programmation Mobile – Android avec Java  
> **Architecture :** Android (Java + Volley) ↔ PHP (POO) ↔ MySQL

---

## 🎯 Objectifs pédagogiques

À la fin de ce TP, vous êtes capable de :

- Récupérer la latitude et la longitude d'un smartphone via le GPS
- Comprendre le rôle des permissions Android liées à la localisation et au réseau
- Envoyer des données d'une application Android vers un service PHP via Volley
- Enregistrer les coordonnées dans une base MySQL
- Structurer un mini projet mobile connecté à un backend

---

## 🏗️ Architecture du système

```
┌─────────────────────────────┐         HTTP POST         ┌──────────────────────────────┐
│   Application Android       │  ─────────────────────►   │   Serveur PHP + MySQL        │
│                             │                            │                              │
│  LocationManager (GPS)      │   latitude, longitude,     │  createPosition.php          │
│  Volley (requête POST)      │   date_position, imei      │  PositionService.create()    │
│  TelephonyManager (IMEI)    │                            │  Table MySQL : position      │
└─────────────────────────────┘                            └──────────────────────────────┘
```

---

## 📁 Structure du projet

```
TP11_Localisation/
│
├── serveur/
│   └── localisation/               ← Dossier à placer dans htdocs/ ou www/
│       ├── classe/
│       │   └── Position.php        ← Classe métier (id, latitude, longitude, date, imei)
│       ├── connexion/
│       │   └── Connexion.php       ← Connexion PDO centralisée
│       ├── dao/
│       │   └── IDao.php            ← Interface CRUD (contrat)
│       ├── service/
│       │   └── PositionService.php ← Service d'accès aux données (implémente IDao)
│       ├── createPosition.php      ← Point d'entrée HTTP (reçoit le POST Android)
│       └── database.sql            ← Script SQL de création de la base
│
└── android/
    └── LocalisationSmartphone/     ← Projet Android Studio
        └── app/src/main/
            ├── java/com/example/localisation/
            │   └── MainActivity.java   ← GPS + Volley + permissions
            ├── res/layout/
            │   └── activity_main.xml  ← Interface simple avec CardView
            ├── res/values/
            │   ├── strings.xml        ← Messages dynamiques GPS
            │   ├── colors.xml
            │   └── themes.xml
            └── AndroidManifest.xml    ← Permissions GPS, INTERNET, READ_PHONE_STATE
```

---

## 🚀 Installation

### Partie serveur (PHP + MySQL)

#### 1. Prérequis
- XAMPP ou WAMP installé et démarré (Apache + MySQL)

#### 2. Déployer les fichiers PHP
```bash
# Copier le dossier localisation/ dans :
# XAMPP  → C:/xampp/htdocs/localisation/
# WAMP   → C:/wamp64/www/localisation/
```

#### 3. Créer la base de données
- Ouvrir **phpMyAdmin** → `http://localhost/phpmyadmin`
- Onglet **SQL** → coller et exécuter le contenu de `database.sql`

```sql
CREATE DATABASE IF NOT EXISTS localisation CHARACTER SET utf8mb4;
USE localisation;

CREATE TABLE position (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    latitude      DOUBLE      NOT NULL,
    longitude     DOUBLE      NOT NULL,
    date_position DATETIME    NOT NULL,
    imei          VARCHAR(50) NOT NULL
);
```

#### 4. Tester avec Postman
```
POST http://localhost/localisation/createPosition.php
Body → form-data :
  latitude      → 48.8566
  longitude     → 2.3522
  date_position → 2024-06-01 10:30:00
  imei          → 123456789012345
```
Réponse attendue :
```json
{ "status": "success", "message": "Position enregistrée avec succès" }
```

---

### Partie Android

#### 1. Ouvrir le projet
- Android Studio → `File > Open` → sélectionner `android/LocalisationSmartphone/`
- Attendre la synchronisation Gradle

#### 2. ⚠️ Configurer l'adresse IP du serveur
Dans `MainActivity.java`, ligne 40 :
```java
private static final String SERVER_IP = "192.168.1.XX"; // ← Remplacer par votre IP locale
```

Pour trouver votre IP locale :
- **Windows** : `ipconfig` dans le terminal → `Adresse IPv4`
- **Linux/Mac** : `ifconfig` → `inet`

> Le smartphone et le serveur doivent être sur le **même réseau Wi-Fi**.

#### 3. Lancer l'application
- Connecter un appareil physique Android (API 24+) ou démarrer un émulateur
- Cliquer sur ▶ **Run**
- Accepter toutes les permissions au démarrage

---

## 📱 Fonctionnement de l'application

| Étape | Action | Code concerné |
|-------|--------|---------------|
| 1 | Demande des permissions GPS + téléphonie | `onRequestPermissionsResult()` |
| 2 | Activation de l'écoute GPS | `startLocationUpdates()` |
| 3 | Réception d'une nouvelle position | `onLocationChanged()` |
| 4 | Affichage des coordonnées | `tvInfo.setText(...)` |
| 5 | Envoi POST via Volley | `sendPositionToServer()` |
| 6 | Insertion en base MySQL | `PositionService.create()` |

### Paramètres GPS
```java
locationManager.requestLocationUpdates(
    LocationManager.GPS_PROVIDER,
    60000,  // 60 secondes minimum entre 2 mises à jour
    150,    // 150 mètres minimum de déplacement
    ...
);
```

---

## 🔑 Concepts clés

### Permissions Android
| Permission | Rôle |
|---|---|
| `ACCESS_FINE_LOCATION` | GPS précis (satellite) |
| `ACCESS_COARSE_LOCATION` | Localisation réseau (moins précise) |
| `INTERNET` | Envoi des données via Volley |
| `READ_PHONE_STATE` | Récupération de l'IMEI |

### Requête Volley (POST)
```java
StringRequest request = new StringRequest(Request.Method.POST, url, ...) {
    @Override
    protected Map<String, String> getParams() {
        HashMap<String, String> params = new HashMap<>();
        params.put("latitude",      String.valueOf(lat));
        params.put("longitude",     String.valueOf(lon));
        params.put("date_position", sdf.format(new Date()));
        params.put("imei",          getImei());
        return params;
    }
};
requestQueue.add(request);
```

### Script PHP — Point d'entrée
```php
if ($_SERVER["REQUEST_METHOD"] == "POST") {
    $position = new Position(null, $_POST['latitude'], $_POST['longitude'],
                             $_POST['date_position'], $_POST['imei']);
    $service->create($position);
    echo json_encode(['status' => 'success']);
}
```

---

## ✅ Vérification du résultat

1. Lancer l'application sur le téléphone
2. Activer le GPS
3. Se déplacer (ou simuler une position dans l'émulateur : `⋮ > Location`)
4. Ouvrir **phpMyAdmin** → base `localisation` → table `position`
5. Chaque position GPS doit apparaître comme une nouvelle ligne

---

## 🎬 Démo

> **Comment ajouter votre vidéo :**
> 1. GitHub → onglet **Issues** → **New Issue**
> 2. Glisser-déposer la vidéo dans la zone de texte
> 3. Copier le lien généré (`https://github.com/user-attachments/assets/...`)
> 4. Coller ci-dessous et fermer l'issue **sans la soumettre**

https://github.com/user-attachments/assets/REMPLACER-PAR-VOTRE-LIEN-ICI

---

## ⚠️ Points d'attention

- Vérifier que smartphone et serveur sont sur le **même réseau Wi-Fi**
- Utiliser `android:usesCleartextTraffic="true"` dans le manifest pour autoriser HTTP (non HTTPS) en local
- Tester d'abord le script PHP seul avec **Postman** avant de lancer l'app
- Sur émulateur : simuler la position via `Extended Controls > Location`
- `getDeviceId()` est déprécié sur Android 10+ → retourne `null` sur certains appareils (remplacé par `"unknown"` dans le code)

---

## 📦 Dépendances Android

```gradle
implementation 'androidx.appcompat:appcompat:1.6.1'
implementation 'com.google.android.material:material:1.11.0'
implementation 'com.android.volley:volley:1.2.1'
```

---

## 🎓 Bilan pédagogique

Ce TP couvre les notions essentielles d'un mini système de géolocalisation connecté :

- ✅ Permissions Android et gestion dynamique
- ✅ API GPS via `LocationManager` et `LocationListener`
- ✅ Communication HTTP avec `Volley`
- ✅ Architecture POO côté serveur PHP (classe, interface, service)
- ✅ Connexion PDO sécurisée et requêtes préparées
- ✅ Stockage persistant en base MySQL

---

## 👨‍💻 Auteur

Projet réalisé dans le cadre du cours de **Programmation Mobile Android avec Java**.