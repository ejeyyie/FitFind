# FitFind
Our thesis project during our 3rd year @ FEU-Alabang 

> **Backend repo:** *[fitfind-backend](https://github.com/ejeyyie/fitfind-backend)*  
> **Status:** *Archived.* This project is no longer maintained.

## Overview
FitFind is an Android app that helps residents of Muntinlupa City find nearby sports facilities and join games with compatible players. Many barangay-level facilities are hard to discover, and finding players with a matching sport, schedule, and skill level is mostly informal. FitFind addresses both problems with two hybrid algorithms:

- **Facility recommendation** using Hybrid Rule-Based Weighted KNN (RB-W-KNN)
- **Player-to-lobby matching** using Hybrid Constraint-Based Jaccard Similarity (CB-JS)

Supported sports: 
- basketball
- volleyball
- badminton
- football
- pickleball
- tennis
- bowling
- billiards

## Features and Screenshots
- **Registration with a skill level quiz**: a 10-question quiz classifies players as Beginner, Intermediate, or Advanced, and the result is saved to their profile.

<p align="center">
<img src="images/login.png" width="199">
<img src="images/regis.png" width="200">
<img src="images/skill_quiz.png" width="200">
</p>

- **Map View**: an interactive Google Map showing your location and nearby sports facilities.

<p align="center">
<img src="images/map.png" width="200">
<img src="images/facility_tapped.png" width="199">
</p>

- **Recommend Facility**: pick a sport, time, and maximum distance to get ranked facility recommendations on a map.

<p align="center">
<img src="images/recommend.png" width="200">
<img src="images/recommend_results.png" width="200">
</p>

- **View Route**: road directions to a facility via the Google Routes API.

<p align="center">
<img src="images/facility.png" width="200">
<img src="images/routes.png" width="200">|
</p>

- **Lobby Management**: create your own lobby, join others, and close or delete lobbies you host.

<div align="center">

| Lobby list | Create lobby | Join lobby |
|:---:|:---:|:---:|
| <img src="images/lobbypage.png" width="250"> | <img src="images/create_lobb.png" width="250"> | <img src="images/join.png" width="250"> |

| Leave lobby | Close lobby |
|:---:|:---:|
| <img src="images/leave.png" width="200"> | <img src="images/close.png" width="200"> |
</div>

- **Find Players**: set your sport, game mode, format, and schedule to get lobbies ranked by how well they match you, including your skill level.

<p align="center">
<img src="images/find.png" width="200">
<img src="images/findresults.png" width="200">
</p>

## Tech Stack
| Layer                | Technology                          |
|----------------------|-------------------------------------|
| Frontend Development | Kotlin, Android Studio, Android SDK |
| Maps and Routing     | Google Maps SDK, Google Routes API  |
| Backend              | FastAPI (Python), hosted on Render  |
| Database             | Firebase Firestore                  |
| Images               | Cloudinay                           |
| Design               | Figma                               |

## System Architecture
FitFind uses a layered client-server architecture:

**Android app (Frontend) → FastAPI on Render (API Gateway) → Backend services → Firebase Firestore**

The backend services are its User Authentication, Facility Recommender, Player-to-Lobby Matching, and Lobby Manager. 
Firestore holds three collections: facilities, users, and lobbies. 
See the [backend repo](https://github.com/ejeyyie/fitfind-backend) for the algorithms and API details.

<p align="center">
<img src="images/system_archi_diagram.png" width="500">
</p>

## Requirements & Prerequistes
- Android Studio 
- A device or emulator running **Android 10 or newer**, with internet access and GPS
- Your own Google Maps API key, Routes API key, and Firebase project (see below)

## Setup
API keys are **not** included in this repository. 
If you're ever curious to run FitFind:

1. Clone the repo.
2. Add your Google Maps and Routes API key to `local.properties`
3. Add your own `google-services.json` from your Firebase project.
4. Point the app at your own backend deployment.

## Disclaimer
This is an academic thesis project, kept here for archiving. 
The original backend and API keys are no longer public, so the app will not work out of the box. 

## The Team That Made It Happen
***Eric V. Tividad Jr.***  
BSCSSE | AN 42 | FEU-Alabang  
*Project Lead & Fullstack Developer*
