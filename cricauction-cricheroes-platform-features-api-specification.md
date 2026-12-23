# CricAuction — Core Cricket Engine & Tournament Pro API Specification
### Comprehensive Platform Features Inspired by CricHeroes (Excluding Community)

> **Document Version**: 1.0.0  
> **Created**: 2026-11-02  
> **Base URL**: `https://api.cricauction.app/api/v1`  
> **WebSocket Gateway**: `wss://api.cricauction.app/ws/v1/scoring`  
> **Auth**: Bearer JWT Token — `Authorization: Bearer <JWT_ACCESS_TOKEN>`  
> **Reference Specs**: 
> - Base Core: [`cricauction-api-specification.md`](./cricauction-api-specification.md) (APIs 1–62)
> - Community & Social: [`cricauction-community-features-api-specification.md`](./cricauction-community-features-api-specification.md) (APIs 63–147)

---

## 1. Executive Summary & Gap Analysis

While the baseline `cricauction-api-specification.md` provides fundamental tournament creation, live player auctions, and rudimentary scoring, and `cricauction-community-features-api-specification.md` addresses the social graph and classifieds, **CricHeroes' flagship strength lies in its industrial-grade matchday execution engine, multi-stage tournament structures, visual cricket analytics, official assignments, and organizer monetization tools.**

This specification defines **76 new REST APIs + 6 Real-Time Scoring WebSocket Events** spanning **11 specialized modules** to bridge the gap between amateur match tracking and international-grade broadcast scoring.

```mermaid
flowchart TD
    subgraph EXISTING["Existing System (APIs 1–62)"]
        E1[Auth & Profiles]
        E2[Tournament Setup & Teams]
        E3[Player Registration]
        E4[Live Auction Engine]
        E5["Basic Matches (5 APIs)"]
    end

    subgraph CRICHEROES_CORE["New Core Cricket & Pro Suite (APIs 148–223)"]
        M22["Module 22: Toss, Pitch & Lineup Management"]
        M23["Module 23: Professional Ball-by-Ball Scoring Engine"]
        M24["Module 24: Rain Rules, DLS Method & Super Overs"]
        M25["Module 25: Visual Match Analytics (Wagon Wheel, Manhattan, Worm)"]
        M26["Module 26: Match Officials (Umpires, Scorers & Fair Play)"]
        M27["Module 27: Multi-Stage Formats & Advanced Points Table (NRR)"]
        M28["Module 28: Tournament Milestones & Boundary Tracker"]
        M29["Module 29: Super Sponsor Management & Ad Deck"]
        M30["Module 30: Team Attendance & Squad RSVP Tracker"]
        M31["Module 31: CricAuction Pro & Subscription Monetization"]
        M32["Module 32: White-Label Tournament App & Live Stream Tickers"]
    end

    EXISTING --> CRICHEROES_CORE
```

---

## 2. Module Index & API Breakdown

| Module # | Module Domain | New APIs | Primary Role | Complexity |
|:---:|:---|:---:|:---|:---:|
| **22** | Match Setup, Toss & Playing XI Lineups | 8 (148–155) | Captain, Organizer, Scorer | Medium |
| **23** | Professional Ball-by-Ball Scoring Engine | 10 (156–165) | Scorer, Umpire | High (ACID) |
| **24** | Rain Rules, DLS Method & Super Overs | 6 (166–171) | Scorer, Organizer | High (Math) |
| **25** | Visual Match Analytics (Wagon Wheel, Manhattan, Worm) | 8 (172–179) | Public, All Roles | Medium |
| **26** | Match Officials Management (Umpires, Scorers & Reports) | 7 (180–186) | Organizer, Umpire | Medium |
| **27** | Multi-Stage Tournament Formats & Advanced NRR Engine | 8 (187–194) | Organizer, Public | High |
| **28** | Tournament Milestones, Boundary Tracker & Awards | 5 (195–199) | Public, All Roles | Low |
| **29** | Tournament Sponsor Management ("Super Sponsor") | 6 (200–205) | Organizer, Sponsors | Medium |
| **30** | Team Attendance & Match RSVP Tracker | 6 (206–211) | Captain, Players | Low |
| **31** | CricAuction Pro Subscription & Monetization | 6 (212–217) | All Users | Medium |
| **32** | White-Label App & Broadcast Graphic Tickers | 6 (218–223) | Organizer, Streamers | High |
| **Total** | **11 Modules** | **76 APIs** | — | **+ 6 WS Events** |

---

## Module 22: Match Setup, Toss & Playing XI Lineups (8 APIs)

> **Domain Scope**: Pre-match configuration including virtual coin toss, bat/bowl decisions, pitch/weather condition logging, final Playing XI selection, impact substitutes, guest players, and emergency in-game substitutions.

```mermaid
sequenceDiagram
    autonumber
    actor CapA as Captain Team A
    actor CapB as Captain Team B
    actor Scorer as Official Scorer
    participant API as Match Engine

    CapA->>API: POST /matches/:id/lineup (Select Playing XI + 4 Subs)
    CapB->>API: POST /matches/:id/lineup (Select Playing XI + 4 Subs)
    Scorer->>API: POST /matches/:id/toss/flip (Virtual Coin Toss)
    API-->>Scorer: Toss Result (Team A Won)
    Scorer->>API: POST /matches/:id/toss/decision (Team A elected to BAT)
    Scorer->>API: POST /matches/:id/start-innings (Strikers & Opening Bowler)
```

---

### API 148. Submit Team Playing XI & Substitutes

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/teams/:teamId/lineup`
- **Access**: Team Captain or Organizer
- **Description**: Submits the confirmed Playing XI, Captain, Vice-Captain, Wicketkeeper, and bench substitutes (including impact player nomination) before the toss.
- **Request Payload**:
```json
{
  "captainPlayerId": "ply_101",
  "viceCaptainPlayerId": "ply_102",
  "wicketKeeperPlayerId": "ply_103",
  "playingXiPlayerIds": [
    "ply_101", "ply_102", "ply_103", "ply_104", "ply_105",
    "ply_106", "ply_107", "ply_108", "ply_109", "ply_110", "ply_111"
  ],
  "substitutePlayerIds": ["ply_112", "ply_113", "ply_114", "ply_115"],
  "impactPlayerNominees": ["ply_112", "ply_113"]
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Playing XI and substitutes locked successfully",
  "data": {
    "matchId": "match_01",
    "teamId": "team_surat_strikers",
    "playingXiCount": 11,
    "substitutesCount": 4,
    "isLocked": true
  }
}
```

---

### API 149. Add Guest / Unregistered Player to Match Lineup

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/teams/:teamId/guest-player`
- **Access**: Team Captain or Organizer
- **Description**: Allows local teams to field emergency guest players who do not have an active platform account without disrupting scoring.
- **Request Payload**:
```json
{
  "fullName": "Suresh Raina (Guest)",
  "mobile": "+919800011122",
  "playingRole": "All-Rounder",
  "battingStyle": "Left-hand bat",
  "bowlingStyle": "Right-arm off break"
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Guest player added to team match roster",
  "data": {
    "guestPlayerId": "ply_guest_9918",
    "fullName": "Suresh Raina (Guest)",
    "isGuest": true
  }
}
```

---

### API 150. Trigger Virtual Coin Toss

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/toss/flip`
- **Access**: Organizer or Scorer
- **Description**: Executes a provably fair virtual coin toss inside the app when no physical coin is available on the ground.
- **Request Payload**:
```json
{
  "callingTeamId": "team_surat_strikers",
  "call": "HEADS"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Coin toss completed",
  "data": {
    "matchId": "match_01",
    "calledByTeamId": "team_surat_strikers",
    "call": "HEADS",
    "tossOutcome": "HEADS",
    "winnerTeamId": "team_surat_strikers",
    "winnerTeamName": "Surat Strikers",
    "timestamp": "2026-11-02T10:00:00Z"
  }
}
```

---

### API 151. Record Toss Decision & Conditions

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/toss/decision`
- **Access**: Organizer or Scorer
- **Request Payload**:
```json
{
  "tossWinnerTeamId": "team_surat_strikers",
  "electedTo": "BAT",
  "pitchCondition": "DRY",
  "weatherCondition": "SUNNY",
  "groundCondition": "HARD_OUTFIELD"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Toss decision recorded",
  "data": {
    "matchId": "match_01",
    "tossSummary": "Surat Strikers won the toss and elected to bat first",
    "pitchCondition": "DRY",
    "weatherCondition": "SUNNY"
  }
}
```

---

### API 152. Configure Custom Match Rules & Overs Limit

- **Method**: `PUT`
- **Endpoint**: `/matches/:matchId/rules`
- **Access**: Organizer or Scorer
- **Description**: Sets match constraints such as overs per bowler, powerplay overs, wide ball penalty runs, and ball material.
- **Request Payload**:
```json
{
  "totalOvers": 20,
  "maxOversPerBowler": 4,
  "ballType": "LEATHER",
  "powerplayOvers": [
    { "type": "MANDATORY", "fromOver": 1, "toOver": 6 },
    { "type": "BATTING", "fromOver": 11, "toOver": 12 }
  ],
  "widePenaltyRuns": 1,
  "noBallPenaltyRuns": 1,
  "freeHitEnabled": true,
  "dlsApplicable": true
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Match rules configured",
  "data": {
    "matchId": "match_01",
    "totalOvers": 20,
    "maxBowlerOvers": 4,
    "freeHitEnabled": true
  }
}
```

---

### API 153. Initialize Match Innings (Opening Players)

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/innings/start`
- **Access**: Scorer
- **Request Payload**:
```json
{
  "inningsNumber": 1,
  "battingTeamId": "team_surat_strikers",
  "bowlingTeamId": "team_city_warriors",
  "strikerPlayerId": "ply_101",
  "nonStrikerPlayerId": "ply_102",
  "openingBowlerPlayerId": "ply_201"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Innings 1 started",
  "data": {
    "inningsNumber": 1,
    "striker": { "id": "ply_101", "name": "Rahul Patel" },
    "nonStriker": { "id": "ply_102", "name": "Akash Shah" },
    "bowler": { "id": "ply_201", "name": "Vivek Joshi" }
  }
}
```

---

### API 154. Substitute Player During Live Match

- **Method**: `PATCH`
- **Endpoint**: `/matches/:matchId/substitute`
- **Access**: Scorer or Captain
- **Description**: Permits swapping a fielder or executing an Impact Player substitution provided the outgoing player has not batted or bowled yet (or under Impact Player rules).
- **Request Payload**:
```json
{
  "teamId": "team_surat_strikers",
  "outgoingPlayerId": "ply_108",
  "incomingPlayerId": "ply_112",
  "reason": "IMPACT_PLAYER",
  "overNumber": 8
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Impact Player introduced successfully",
  "data": {
    "replacedPlayerId": "ply_108",
    "activePlayerId": "ply_112",
    "overNumber": 8
  }
}
```

---

### API 155. Get Pre-Match Lineup & Toss Summary

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/pre-match-summary`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "matchId": "match_01",
    "toss": {
      "winner": "Surat Strikers",
      "decision": "BAT",
      "summary": "Surat Strikers won the toss and chose to bat"
    },
    "conditions": { "pitch": "DRY", "weather": "SUNNY", "ball": "LEATHER" },
    "teams": {
      "team1": {
        "id": "team_surat_strikers",
        "name": "Surat Strikers",
        "captain": "Rahul Patel",
        "wicketKeeper": "Akash Shah",
        "playingXi": [ { "id": "ply_101", "name": "Rahul Patel", "role": "Batsman" } ]
      },
      "team2": {
        "id": "team_city_warriors",
        "name": "City Warriors",
        "captain": "Karan Mehta",
        "wicketKeeper": "Pooja Shah",
        "playingXi": [ { "id": "ply_201", "name": "Vivek Joshi", "role": "Bowler" } ]
      }
    }
  }
}
```

---

## Module 23: Professional Ball-by-Ball Scoring Engine (10 APIs + 6 WS Events)

> **Domain Scope**: Real-time delivery logging supporting standard runs, boundary checks, all extras (wide, no-ball, leg bye, bye, penalty), complex dismissals (run-outs with fielder attribution, stumpings, hit wicket, retired hurt), delivery spatial coordinates (wagon wheel angles, pitch landing spots), undo delivery, and over finalization.

```mermaid
flowchart TD
    Delivery[Scorer inputs delivery] --> ExtrasCheck{Is Extra?}
    ExtrasCheck -->|Wide / No Ball| Penalize[Add Runs + No Legal Ball Counted]
    ExtrasCheck -->|Leg Bye / Bye| ExtraRun[Add Runs to Team Score]
    ExtrasCheck -->|None / Normal| BatRun[Add Runs to Batter + Team]

    Delivery --> WicketCheck{Is Wicket?}
    WicketCheck -->|Bowled / Caught / LBW| BowlerWicket[Credit Wicket to Bowler]
    WicketCheck -->|Run Out / Obstructing| FieldWicket[Team Wicket, No Bowler Credit]
    WicketCheck -->|None| Continue[Update Over Count]

    Delivery --> CoordLog[Record Wagon Wheel Angle & Pitch Map Coord]
    CoordLog --> ACID[Commit to PostgreSQL in One Transaction]
    ACID --> Broadcast[Broadcast SCORING_BALL_UPDATE WebSocket Event]
```

---

### API 156. Record Granular Delivery (Ball Entry)

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/deliveries`
- **Access**: Assigned Scorer or Organizer
- **Description**: The core transactional endpoint executed on every ball bowled. Atomically updates bowler figures, batter scores, team total, partnership, and wagon wheel metadata.
- **Request Payload**:
```json
{
  "inningsNumber": 1,
  "overNumber": 14,
  "ballNumberInOver": 3,
  "bowlerId": "ply_201",
  "strikerId": "ply_101",
  "nonStrikerId": "ply_102",
  "runsOffBat": 4,
  "extraType": null,
  "extraRuns": 0,
  "isBoundary": true,
  "boundaryType": "FOUR",
  "isWicket": false,
  "dismissal": null,
  "coordinates": {
    "wagonWheelAngleDegrees": 45.5,
    "wagonWheelZone": "COVER",
    "wagonWheelDistanceMeters": 68.2,
    "pitchMapX": 1.2,
    "pitchMapY": 8.4,
    "pitchLength": "GOOD_LENGTH",
    "pitchLine": "OUTSIDE_OFF_STUMP"
  },
  "ballSpeedKmph": 132.4
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Delivery logged",
  "data": {
    "deliveryId": "del_849201",
    "inningsScore": {
      "runs": 118,
      "wickets": 2,
      "overs": "14.3",
      "crr": 8.14
    },
    "striker": { "id": "ply_101", "runs": 58, "balls": 34, "fours": 7, "sixes": 2 },
    "bowler": { "id": "ply_201", "overs": "2.3", "maidens": 0, "runs": 24, "wickets": 1 },
    "nextFreeHit": false
  }
}
```

---

### API 157. Record Wicket Delivery

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/deliveries/wicket`
- **Access**: Scorer
- **Description**: Handles complex dismissal mechanics with fielder credits (e.g., relay run-outs, assisted catches) and striker replacement.
- **Request Payload**:
```json
{
  "inningsNumber": 1,
  "overNumber": 14,
  "ballNumberInOver": 4,
  "bowlerId": "ply_201",
  "strikerId": "ply_101",
  "nonStrikerId": "ply_102",
  "dismissal": {
    "type": "RUN_OUT",
    "dismissedPlayerId": "ply_102",
    "dismissedRole": "NON_STRIKER",
    "primaryFielderId": "ply_204",
    "secondaryFielderId": "ply_201",
    "isDirectHit": false,
    "runsCompletedBeforeOut": 1
  },
  "nextBatsmanId": "ply_104"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Wicket recorded",
  "data": {
    "deliveryId": "del_849202",
    "fallOfWicket": {
      "wicketNumber": 3,
      "teamScore": 119,
      "overs": "14.4",
      "dismissedPlayer": "Akash Shah",
      "howOut": "run out (Karan / Vivek)"
    },
    "newBatsmanAtCrease": "ply_104"
  }
}
```

---

### API 158. Undo Last Delivery

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/deliveries/undo`
- **Access**: Scorer
- **Description**: Reverts the last ball recorded, perfectly restoring batsman runs, balls faced, bowler figures, extras count, and partnership totals.
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Last delivery reverted successfully",
  "data": {
    "restoredScore": {
      "runs": 118,
      "wickets": 2,
      "overs": "14.3"
    },
    "activeStrikerId": "ply_101",
    "activeBowlerId": "ply_201"
  }
}
```

---

### API 159. Edit Historical Delivery in Over

- **Method**: `PATCH`
- **Endpoint**: `/matches/:matchId/deliveries/:deliveryId`
- **Access**: Scorer or Organizer
- **Description**: Fixes an erroneous record from earlier in the match (e.g., dot ball misattributed as wide) and recalculates the cascade of scores automatically.
- **Request Payload**:
```json
{
  "correctedRunsOffBat": 1,
  "correctedExtraType": null,
  "correctedExtraRuns": 0
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Delivery corrected and scorecard reconciled"
}
```

---

### API 160. Complete Over & Select Next Bowler

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/overs/complete`
- **Access**: Scorer
- **Description**: Finalizes over boundary, enforces maximum overs per bowler constraints, swaps striker/non-striker ends, and sets the next bowler.
- **Request Payload**:
```json
{
  "completedOverNumber": 15,
  "nextBowlerPlayerId": "ply_203"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "completedOver": 15,
    "maidenOver": false,
    "runsInOver": 8,
    "newStriker": "ply_104",
    "newNonStriker": "ply_101",
    "incomingBowler": {
      "id": "ply_203",
      "name": "Hardik Shah",
      "oversRemaining": 2
    }
  }
}
```

---

### API 161. Retire Batsman (Hurt / Out)

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/batsman/retire`
- **Access**: Scorer
- **Request Payload**:
```json
{
  "playerId": "ply_101",
  "retirementType": "RETIRED_HURT",
  "incomingBatsmanId": "ply_105"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Batsman marked as Retired Hurt",
  "data": {
    "retiredPlayerId": "ply_101",
    "canResumeLater": true,
    "activeStrikerId": "ply_105"
  }
}
```

---

### API 162. Add Commentator Delivery Note

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/deliveries/:deliveryId/commentary`
- **Access**: Scorer or Assigned Commentator
- **Request Payload**:
```json
{
  "commentaryText": "CRACKING SHOT! Dances down the pitch and lofts it cleanly inside-out over extra cover for four!",
  "isMilestone": false
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Commentary note appended"
}
```

---

### API 163. Conclude Innings

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/innings/:inningsNumber/conclude`
- **Access**: Scorer
- **Description**: Finalizes the innings (All Out, Overs Completed, or Declared), locks the total, and sets the target for the second innings.
- **Request Payload**:
```json
{
  "reason": "OVERS_COMPLETED"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "inningsNumber": 1,
    "totalRuns": 164,
    "totalWickets": 6,
    "totalOvers": 20.0,
    "targetRuns": 165,
    "requiredRunRate": 8.25
  }
}
```

---

### API 164. End Match & Declare Winner

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/finalize`
- **Access**: Scorer or Organizer
- **Request Payload**:
```json
{
  "winnerTeamId": "team_surat_strikers",
  "winMargin": "44 runs",
  "playerOfTheMatchId": "ply_101",
  "bestBatsmanId": "ply_101",
  "bestBowlerId": "ply_201"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Match finalized and points table updated",
  "data": {
    "matchId": "match_01",
    "status": "COMPLETED",
    "result": "Surat Strikers won by 44 runs",
    "playerOfTheMatch": "Rahul Patel (94 runs)"
  }
}
```

---

### API 165. Live Match State Snapshot (Full Sync)

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/live-state`
- **Access**: Public / Authenticated
- **Response (200 OK)**: Returns complete current match state including both team scorecards, live ball-by-ball ticker, current partnerships, remaining overs, and field radar.

---

### WebSocket Real-Time Match Events

Connected via: `wss://api.cricauction.app/ws/v1/scoring?matchId=<ID>&token=<JWT>`

| Event Name | Direction | Payload Key Content |
|:---|:---:|:---|
| `MATCH_BALL_LOGGED` | Server → Client | Current ball outcome, team score, striker/bowler stats, CRR/RRR |
| `MATCH_WICKET_FALL` | Server → Client | Fall of wicket card, batsman dismissed, new batsman, partnership reset |
| `MATCH_OVER_END` | Server → Client | Over summary, bowler figures, over maiden status, end swap |
| `MATCH_MILESTONE` | Server → Client | Batsman 50/100, bowler 3-fer/5-fer, team 100/150 animation trigger |
| `MATCH_DLS_UPDATE` | Server → Client | Revised overs, adjusted target score, par score curve |
| `MATCH_RESULT_DECLARED` | Server → Client | Final result banner, Player of the Match, updated standings summary |

---

## Module 24: Rain Rules, DLS Method & Super Overs (6 APIs)

> **Domain Scope**: Mathematical implementation of the Duckworth-Lewis-Stern (DLS Version 5.0) method for rain-affected games, target recalculation, live par-score ticker, and full Super Over eliminator engine for ties.

---

### API 166. Log Weather Interruption (Rain Delay)

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/interruption/start`
- **Access**: Organizer or Scorer
- **Request Payload**:
```json
{
  "reason": "RAIN",
  "interruptedAtOver": 12.2,
  "inningsNumber": 2
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Match halted due to rain",
  "data": { "interruptedAt": "2026-11-02T11:45:00Z" }
}
```

---

### API 167. Apply DLS Target Recalculation

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/dls/recalculate`
- **Access**: Organizer or Scorer
- **Description**: Uses ICC-compliant standard DLS formula tables to compute revised targets based on overs lost and wickets lost at stoppage.
- **Request Payload**:
```json
{
  "interruptedAtOver": 12.2,
  "wicketsLostAtStoppage": 3,
  "originalOvers": 20,
  "revisedOvers": 15,
  "team1TotalRuns": 164
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "method": "DLS_V5_STANDARD",
    "team1ResourcesUsedPercent": 100.0,
    "team2ResourcesAvailablePercent": 82.4,
    "revisedTargetRuns": 136,
    "oversRemaining": 2.4,
    "parScoreAtRestart": 112
  }
}
```

---

### API 168. Get Live DLS Par Score Table

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/dls/par-score`
- **Access**: Public / Authenticated
- **Description**: Delivers a ball-by-ball par score chart so scorers and viewers know if the chasing team is ahead of the DLS curve at any moment.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "currentOver": 12.2,
    "currentScore": 104,
    "wicketsDown": 3,
    "parScore": 98,
    "status": "AHEAD_BY_6_RUNS"
  }
}
```

---

### API 169. Initiate Super Over (Tied Match)

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/super-over/start`
- **Access**: Scorer or Organizer
- **Description**: Initializes an independent 1-over eliminator inning with 2 wickets max per side without contaminating main match career statistics.
- **Request Payload**:
```json
{
  "battingFirstTeamId": "team_city_warriors",
  "bowlingFirstTeamId": "team_surat_strikers",
  "strikerPlayerId": "ply_202",
  "nonStrikerPlayerId": "ply_203",
  "bowlerPlayerId": "ply_101"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Super Over commenced",
  "data": {
    "superOverId": "so_001",
    "maxWickets": 2,
    "maxOvers": 1.0
  }
}
```

---

### API 170. Record Super Over Delivery

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/super-over/deliveries`
- **Access**: Scorer
- **Request Payload**: Same schema as standard ball entry (API 156), flagged under Super Over ledger.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "ball": 5,
    "superOverScore": "14/1",
    "targetForTeam2": 15
  }
}
```

---

### API 171. Conclude Super Over & Set Match Outcome

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/super-over/finalize`
- **Access**: Scorer
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Super Over finished",
  "data": {
    "winnerTeamId": "team_surat_strikers",
    "result": "Surat Strikers won the Super Over by 3 runs"
  }
}
```

---

## Module 25: Visual Match Analytics (Wagon Wheel, Manhattan, Worm) (8 APIs)

> **Domain Scope**: Advanced televised-style match statistics, run rate curves, Manhattan over-by-over histograms, Worm cumulative progress curves, Wagon Wheel zones, pitch heat maps, and partnership records.

---

### API 172. Get Match Manhattan Graph (Over-by-Over Runs)

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/analytics/manhattan`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "team1": {
      "teamId": "team_surat_strikers",
      "overs": [
        { "over": 1, "runs": 6, "wickets": 0 },
        { "over": 2, "runs": 14, "wickets": 1 },
        { "over": 6, "runs": 18, "wickets": 0 }
      ]
    },
    "team2": {
      "teamId": "team_city_warriors",
      "overs": [
        { "over": 1, "runs": 4, "wickets": 0 },
        { "over": 2, "runs": 8, "wickets": 1 }
      ]
    }
  }
}
```

---

### API 173. Get Match Worm Graph (Comparative Cumulative Progression)

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/analytics/worm`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "progression": [
      { "over": 0.0, "team1Runs": 0, "team2Runs": 0 },
      { "over": 1.0, "team1Runs": 6, "team2Runs": 4 },
      { "over": 5.0, "team1Runs": 48, "team2Runs": 38 },
      { "over": 20.0, "team1Runs": 164, "team2Runs": 120 }
    ],
    "team1Wickets": [ { "over": 2.4, "score": 20 } ],
    "team2Wickets": [ { "over": 1.2, "score": 8 } ]
  }
}
```

---

### API 174. Get Match Wagon Wheel (Field Scoring Zones)

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/analytics/wagon-wheel`
- **Access**: Public / Authenticated
- **Query Params**: `playerId=ply_101&innings=1`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "playerId": "ply_101",
    "playerName": "Rahul Patel",
    "totalRunsLogged": 94,
    "shots": [
      { "runs": 4, "angle": 45.2, "distance": 68.0, "zone": "COVER", "over": 3.2 },
      { "runs": 6, "angle": 135.0, "distance": 84.5, "zone": "MID_WICKET", "over": 11.4 }
    ],
    "zoneDistribution": {
      "fineLeg": 12,
      "squareLeg": 8,
      "midWicket": 28,
      "longOn": 14,
      "longOff": 16,
      "cover": 10,
      "point": 4,
      "thirdMan": 2
    }
  }
}
```

---

### API 175. Get Pitch Delivery Map (Bowler Pitching Lengths)

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/analytics/pitch-map`
- **Access**: Public / Authenticated
- **Query Params**: `bowlerId=ply_201`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "bowlerId": "ply_201",
    "bowlerName": "Vivek Joshi",
    "totalDeliveries": 24,
    "lengths": {
      "yorker": 4,
      "fullLength": 8,
      "goodLength": 10,
      "shortPitch": 2
    },
    "lines": {
      "outsideOff": 14,
      "onStumps": 8,
      "downLeg": 2
    }
  }
}
```

---

### API 176. Get Match Partnerships Breakdown

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/analytics/partnerships`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "wicketNumber": 1,
      "runs": 42,
      "balls": 26,
      "player1": { "name": "Rahul Patel", "runs": 28, "balls": 15 },
      "player2": { "name": "Akash Shah", "runs": 12, "balls": 11 },
      "extras": 2
    },
    {
      "wicketNumber": 2,
      "runs": 76,
      "balls": 48,
      "player1": { "name": "Rahul Patel", "runs": 44, "balls": 28 },
      "player2": { "name": "Hardik Shah", "runs": 30, "balls": 20 }
    }
  ]
}
```

---

### API 177. Get Head-to-Head (H2H) Team Matchup

- **Method**: `GET`
- **Endpoint**: `/analytics/head-to-head/teams`
- **Access**: Public / Authenticated
- **Query Params**: `team1Id=team_surat_strikers&team2Id=team_city_warriors`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "totalMatches": 5,
    "team1Wins": 3,
    "team2Wins": 2,
    "ties": 0,
    "team1HighestScore": 192,
    "team2HighestScore": 178,
    "lastEncounterWinner": "Surat Strikers"
  }
}
```

---

### API 178. Get Batter vs Bowler Matchup Face-Off

- **Method**: `GET`
- **Endpoint**: `/analytics/faceoff`
- **Access**: Public / Authenticated
- **Query Params**: `batsmanId=ply_101&bowlerId=ply_201`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "batsmanName": "Rahul Patel",
    "bowlerName": "Vivek Joshi",
    "ballsFaced": 38,
    "runsScored": 54,
    "timesDismissed": 2,
    "strikeRate": 142.1,
    "dots": 14,
    "fours": 6,
    "sixes": 2
  }
}
```

---

### API 179. Get Real-Time Match MVP Points Breakdown

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/mvp`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "leader": { "playerId": "ply_101", "name": "Rahul Patel", "totalPoints": 98.4 },
    "rankings": [
      {
        "rank": 1,
        "playerId": "ply_101",
        "name": "Rahul Patel",
        "battingPoints": 78.4,
        "bowlingPoints": 0,
        "fieldingPoints": 20.0,
        "totalPoints": 98.4
      },
      {
        "rank": 2,
        "playerId": "ply_201",
        "name": "Vivek Joshi",
        "battingPoints": 10.0,
        "bowlingPoints": 65.0,
        "fieldingPoints": 0,
        "totalPoints": 75.0
      }
    ]
  }
}
```

---

## Module 26: Match Officials Management (Umpires, Scorers & Fair Play) (7 APIs)

> **Domain Scope**: Certified registration of match officials, assignment of Main Umpire, Leg Umpire, Third Umpire, and Official Scorer, digital check-in, fair play scoring, and post-match discipline reports.

---

### API 180. Assign Officials to Fixture

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/officials`
- **Access**: Organizer
- **Request Payload**:
```json
{
  "mainUmpireUserId": "usr_ump_01",
  "legUmpireUserId": "usr_ump_02",
  "thirdUmpireUserId": "usr_ump_03",
  "officialScorerUserId": "usr_scr_01"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Officials assigned and notified"
}
```

---

### API 181. Official Match Check-In (Ground Arrival)

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/officials/check-in`
- **Access**: Authenticated Official
- **Request Payload**:
```json
{
  "role": "MAIN_UMPIRE",
  "latitude": 21.158,
  "longitude": 72.82
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Check-in verified on ground"
}
```

---

### API 182. Submit Post-Match Fair Play & Pitch Report

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/officials/report`
- **Access**: Main Umpire
- **Request Payload**:
```json
{
  "pitchRating": "GOOD",
  "outfieldRating": "EXCELLENT",
  "fairPlayScores": [
    { "teamId": "team_surat_strikers", "score": 9.5, "comments": "Exemplary conduct" },
    { "teamId": "team_city_warriors", "score": 8.0, "comments": "Minor dissent in 14th over" }
  ],
  "disciplinaryIncidents": []
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Official match report submitted"
}
```

---

### API 183. List My Officiating Assignments

- **Method**: `GET`
- **Endpoint**: `/officials/my-assignments`
- **Access**: Authenticated Official
- **Query Params**: `status=UPCOMING|COMPLETED`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "matchId": "match_01",
      "tournamentName": "Surat Premier League",
      "role": "MAIN_UMPIRE",
      "scheduledAt": "2026-11-05T15:00:00Z",
      "venue": "Lalbhai Stadium"
    }
  ]
}
```

---

### API 184. Register Official Credentials & Certification

- **Method**: `POST`
- **Endpoint**: `/officials/certifications`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "officialType": "UMPIRE",
  "associationName": "Gujarat Cricket Association",
  "certificationLevel": "LEVEL_1",
  "licenseNumber": "GCA_UMP_8492"
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Certification profile registered"
}
```

---

### API 185. Search Certified Match Officials

- **Method**: `GET`
- **Endpoint**: `/officials/directory`
- **Access**: Organizer
- **Query Params**: `city=surat&type=UMPIRE|SCORER&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "userId": "usr_ump_01",
        "name": "Manish Patel",
        "type": "UMPIRE",
        "rating": 4.8,
        "matchesOfficiated": 142
      }
    ]
  }
}
```

---

### API 186. Rate Official (Captain Feedback)

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/officials/:officialId/rating`
- **Access**: Captain
- **Request Payload**:
```json
{
  "rating": 5,
  "feedback": "Consistent decisions and polite communication."
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Feedback submitted"
}
```

---

## Module 27: Multi-Stage Tournament Formats & Advanced Points Table (8 APIs)

> **Domain Scope**: Complex tournament brackets (Group Stage + Knockout, Double Elimination, Super 8s, IPL-style Playoffs), automated Net Run Rate (NRR) calculators handling all ICC tie-break rules, and automatic fixture progression.

```mermaid
flowchart LR
    GroupA["Pool A (4 Teams)"] -->|Top 2| Super8["Super 8 Stage"]
    GroupB["Pool B (4 Teams)"] -->|Top 2| Super8

    Super8 -->|Rank 1 vs 2| Q1["Qualifier 1"]
    Super8 -->|Rank 3 vs 4| Elim["Eliminator"]

    Q1 -->|Winner| Final["Grand Final"]
    Q1 -->|Loser| Q2["Qualifier 2"]
    Elim -->|Winner| Q2

    Q2 -->|Winner| Final
```

---

### API 187. Configure Multi-Stage Tournament Structure

- **Method**: `POST`
- **Endpoint**: `/tournaments/:id/structure`
- **Access**: Organizer
- **Description**: Sets up tournament architecture: Groups, stages, progression rules, and playoff brackets.
- **Request Payload**:
```json
{
  "format": "GROUPS_AND_IPL_PLAYOFFS",
  "groups": [
    { "name": "Pool A", "teamIds": [1, 2, 3, 4] },
    { "name": "Pool B", "teamIds": [5, 6, 7, 8] }
  ],
  "progression": {
    "teamsPerGroupAdvancing": 2,
    "playoffStructure": "IPL_STYLE",
    "hasThirdPlaceMatch": false
  }
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Tournament format and groups configured"
}
```

---

### API 188. Generate Automated Tournament Schedule (Fixtures Generator)

- **Method**: `POST`
- **Endpoint**: `/tournaments/:id/fixtures/auto-generate`
- **Access**: Organizer
- **Request Payload**:
```json
{
  "startDate": "2026-11-10",
  "matchesPerDay": 2,
  "matchTimings": ["09:00", "14:00"],
  "grounds": ["Lalbhai Stadium", "Victory Turf"],
  "interGroupMatches": false
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "16 league fixtures scheduled automatically",
  "data": { "totalMatchesCreated": 16 }
}
```

---

### API 189. Get Group-Wise Standings & Advanced NRR Breakdown

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/groups/:groupName/standings`
- **Access**: Public / Authenticated
- **Description**: Delivers detailed points table with exact runs scored/overs batted and runs conceded/overs bowled breakdown for transparent NRR verification.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "group": "Pool A",
    "teams": [
      {
        "rank": 1,
        "teamId": 1,
        "teamName": "Surat Strikers",
        "played": 3,
        "won": 3,
        "lost": 0,
        "tied": 0,
        "nr": 0,
        "points": 6,
        "forRuns": 482,
        "forOvers": 58.2,
        "againstRuns": 390,
        "againstOvers": 60.0,
        "nrr": "+1.428",
        "qualificationStatus": "QUALIFIED_FOR_PLAYOFFS"
      }
    ]
  }
}
```

---

### API 190. Calculate "What If" NRR Scenario (Qualification Predictor)

- **Method**: `POST`
- **Endpoint**: `/tournaments/:id/nrr/predictor`
- **Access**: Public / Authenticated
- **Description**: An interactive tool allowing fans and captains to simulate required margin of victory (runs or overs to chase) to qualify.
- **Request Payload**:
```json
{
  "targetTeamId": 2,
  "upcomingMatchId": "match_08",
  "battingFirst": true,
  "projectedScore": 160
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "scenario": "To surpass Surat Strikers on NRR, City Warriors must restrict the opponent to 122 runs or fewer (win by 38+ runs)."
  }
}
```

---

### API 191. Get Interactive Tournament Playoff Bracket Tree

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/playoffs/bracket`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "qualifier1": {
      "matchId": "match_q1",
      "team1": "Surat Strikers",
      "team2": "City Warriors",
      "winnerMovesTo": "FINAL",
      "loserMovesTo": "QUALIFIER_2"
    },
    "eliminator": {
      "matchId": "match_elim",
      "team1": "Lions XI",
      "team2": "Coastal Riders",
      "winnerMovesTo": "QUALIFIER_2",
      "loserMovesTo": "ELIMINATED"
    },
    "qualifier2": { "matchId": "match_q2" },
    "final": { "matchId": "match_final" }
  }
}
```

---

### API 192. Advance Playoff Winner to Next Bracket Slot

- **Method**: `POST`
- **Endpoint**: `/tournaments/:id/playoffs/advance`
- **Access**: Organizer
- **Request Payload**:
```json
{
  "completedMatchId": "match_q1",
  "winnerTeamId": 1
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Surat Strikers seeded into Final slot"
}
```

---

### API 193. Configure Custom Tie-Breaker Priority Order

- **Method**: `PUT`
- **Endpoint**: `/tournaments/:id/tie-breaker-rules`
- **Access**: Organizer
- **Request Payload**:
```json
{
  "priorityOrder": [
    "POINTS",
    "MOST_WINS",
    "HEAD_TO_HEAD",
    "NET_RUN_RATE",
    "FAIR_PLAY_POINTS"
  ]
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Tie-break rules updated"
}
```

---

### API 194. Recalculate Tournament Points Table

- **Method**: `POST`
- **Endpoint**: `/tournaments/:id/standings/recalculate`
- **Access**: Organizer
- **Description**: Reconciles the standings from scratch across all verified completed match records.
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Standings reconciled successfully"
}
```

---

## Module 28: Tournament Milestones, Boundary Tracker & Awards (5 APIs)

> **Domain Scope**: IPL-style tournament aggregate counters (Total 4s, Total 6s, Total runs, Total wickets, Centuries, Fifties, Hat-tricks), and official tournament award leaderboards (Orange Cap, Purple Cap, Most Sixes Award, Tournament MVP).

---

### API 195. Get Tournament Boundary & Ball Milestone Tracker

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/boundary-tracker`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "totalMatchesPlayed": 14,
    "totalRunsScored": 4218,
    "totalFours": 384,
    "totalSixes": 192,
    "centuriesCount": 2,
    "fiftiesCount": 18,
    "hatTricksCount": 1,
    "maidensCount": 8,
    "highestTeamTotal": { "score": 218, "team": "Surat Strikers" },
    "lowestTeamTotal": { "score": 84, "team": "Coastal Riders" }
  }
}
```

---

### API 196. Get Tournament Top Run Scorers (Orange Cap Race)

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/leaderboards/top-scorers`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "rank": 1,
      "playerId": "ply_101",
      "name": "Rahul Patel",
      "team": "Surat Strikers",
      "runs": 320,
      "innings": 5,
      "average": 80.0,
      "strikeRate": 154.2,
      "fifties": 3,
      "centuries": 0,
      "isCapHolder": true
    }
  ]
}
```

---

### API 197. Get Tournament Top Wicket Takers (Purple Cap Race)

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/leaderboards/top-bowlers`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "rank": 1,
      "playerId": "ply_201",
      "name": "Vivek Joshi",
      "team": "City Warriors",
      "wickets": 12,
      "overs": 18.0,
      "economy": 5.83,
      "bestBowling": "4/18",
      "isCapHolder": true
    }
  ]
}
```

---

### API 198. Get Maximum Sixes Leaderboard

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/leaderboards/maximum-sixes`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "rank": 1,
      "playerId": "ply_101",
      "name": "Rahul Patel",
      "team": "Surat Strikers",
      "sixes": 18,
      "longestSixMeters": 98.4
    }
  ]
}
```

---

### API 199. Get Final Tournament Awards Summary

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/final-awards`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "champion": { "teamId": 1, "name": "Surat Strikers" },
    "runnerUp": { "teamId": 2, "name": "City Warriors" },
    "playerOfTheTournament": { "name": "Rahul Patel", "mvpPoints": 420 },
    "orangeCap": { "name": "Rahul Patel", "runs": 320 },
    "purpleCap": { "name": "Vivek Joshi", "wickets": 12 },
    "maximumSixes": { "name": "Rahul Patel", "sixes": 18 },
    "fairPlayAward": { "team": "Surat Strikers", "score": 9.4 }
  }
}
```

---

## Module 29: Tournament Sponsor Management ("Super Sponsor") (6 APIs)

> **Domain Scope**: Digital sponsorship deck creation, sponsor logo asset uploading, banner placement targeting (scorecard header, live streaming lower-third, boundary celebration graphic), and impression reach analytics.

---

### API 200. Create Tournament Sponsor Tier & Listing

- **Method**: `POST`
- **Endpoint**: `/tournaments/:id/sponsors`
- **Access**: Organizer
- **Request Payload**:
```json
{
  "brandName": "Gujarat Tea Processors",
  "tier": "TITLE_SPONSOR",
  "websiteUrl": "https://example.com/gujarat-tea",
  "placementSlots": [
    "SCORECARD_HEADER",
    "STREAM_OVERLAY",
    "FOURS_SIXTIES_POPUP",
    "TOURNAMENT_HOME_BANNER"
  ]
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Sponsor created",
  "data": { "sponsorId": "spn_8492" }
}
```

---

### API 201. Upload Sponsor Brand Assets (Logos & Banners)

- **Method**: `POST`
- **Endpoint**: `/tournaments/:id/sponsors/:sponsorId/assets`
- **Access**: Organizer
- **Headers**: `Content-Type: multipart/form-data`
- **Form Data**: `logoSquare: <file>, bannerLandscape: <file>`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "logoUrl": "https://cdn.cricauction.app/sponsors/spn_8492_logo.png",
    "bannerUrl": "https://cdn.cricauction.app/sponsors/spn_8492_banner.png"
  }
}
```

---

### API 202. List Active Tournament Sponsors

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/sponsors`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "sponsorId": "spn_8492",
      "brandName": "Gujarat Tea Processors",
      "tier": "TITLE_SPONSOR",
      "logoUrl": "https://cdn.cricauction.app/sponsors/spn_8492_logo.png",
      "bannerUrl": "https://cdn.cricauction.app/sponsors/spn_8492_banner.png"
    }
  ]
}
```

---

### API 203. Record Sponsor Impression / Click

- **Method**: `POST`
- **Endpoint**: `/sponsors/:sponsorId/analytics`
- **Access**: Public
- **Request Payload**:
```json
{
  "eventType": "IMPRESSION",
  "placement": "SCORECARD_HEADER",
  "matchId": "match_01"
}
```
- **Response (200 OK)**:
```json
{ "success": true }
```

---

### API 204. Get Sponsor ROI & Performance Report

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/sponsors/:sponsorId/report`
- **Access**: Organizer
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "sponsorId": "spn_8492",
    "brandName": "Gujarat Tea Processors",
    "totalImpressions": 84200,
    "totalClicks": 3410,
    "uniqueUsersReached": 24800,
    "topPlacement": "SCORECARD_HEADER"
  }
}
```

---

### API 205. Remove / Deactivate Sponsor

- **Method**: `DELETE`
- **Endpoint**: `/tournaments/:id/sponsors/:sponsorId`
- **Access**: Organizer
- **Response (200 OK)**:
```json
{ "success": true, "message": "Sponsor removed" }
```

---

## Module 30: Team Attendance & Match RSVP Tracker (6 APIs)

> **Domain Scope**: Solves amateur cricket captain coordination chaos. Captain triggers match attendance call -> registered squad members reply "Available", "Unavailable", or "Tentative" with one tap -> Captain reviews response roster and selects Playing XI.

---

### API 206. Create Match Availability Poll

- **Method**: `POST`
- **Endpoint**: `/teams/:teamId/matches/:matchId/attendance/poll`
- **Access**: Captain
- **Request Payload**:
```json
{
  "rsvpDeadline": "2026-11-04T18:00:00Z",
  "matchCallTime": "14:15",
  "groundLocation": "Lalbhai Stadium",
  "notes": "White jerseys required. Please be on time for warmups."
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Availability poll sent to all 15 squad members"
}
```

---

### API 207. Player RSVP Submission (One-Tap Attendance)

- **Method**: `POST`
- **Endpoint**: `/teams/:teamId/matches/:matchId/attendance/rsvp`
- **Access**: Squad Player
- **Request Payload**:
```json
{
  "status": "AVAILABLE",
  "note": "Reaching ground by 2:00 PM"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "RSVP recorded as Available"
}
```

---

### API 208. Get Team Match Attendance Roster

- **Method**: `GET`
- **Endpoint**: `/teams/:teamId/matches/:matchId/attendance`
- **Access**: Captain or Squad Member
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "summary": {
      "available": 12,
      "unavailable": 2,
      "tentative": 1,
      "pendingResponse": 0
    },
    "roster": [
      {
        "playerId": "ply_101",
        "playerName": "Rahul Patel",
        "role": "Batsman",
        "status": "AVAILABLE",
        "responseTime": "2026-11-03T10:12:00Z"
      },
      {
        "playerId": "ply_109",
        "playerName": "Vikas Rao",
        "role": "Bowler",
        "status": "UNAVAILABLE",
        "note": "Traveling out of town"
      }
    ]
  }
}
```

---

### API 209. Send Push Ping to Unresponsive Players

- **Method**: `POST`
- **Endpoint**: `/teams/:teamId/matches/:matchId/attendance/remind`
- **Access**: Captain
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Reminder notification dispatched to 3 players"
}
```

---

### API 210. Captain Override Player Availability

- **Method**: `PATCH`
- **Endpoint**: `/teams/:teamId/matches/:matchId/attendance/:playerId`
- **Access**: Captain
- **Request Payload**:
```json
{ "status": "AVAILABLE", "overrideReason": "Spoke on phone" }
```
- **Response (200 OK)**:
```json
{ "success": true, "message": "Player status updated" }
```

---

### API 211. Export Attendance Sheet to PDF / WhatsApp Text

- **Method**: `GET`
- **Endpoint**: `/teams/:teamId/matches/:matchId/attendance/export`
- **Access**: Captain
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "formattedText": "🏏 Surat Strikers Match Day Attendance (5 Nov):\n✅ Available (12): Rahul, Akash, Vivek...\n❌ Unavailable (2): Vikas, Dev\n⏰ Call Time: 2:15 PM @ Lalbhai Stadium"
  }
}
```

---

## Module 31: CricAuction Pro Subscription & Monetization (6 APIs)

> **Domain Scope**: Subscription membership (CricAuction Pro / Gold), ad-free platform experience, advanced CricInsights unlock, face-off tools, and Razorpay/Stripe checkout webhooks.

---

### API 212. List Available Pro Subscription Plans

- **Method**: `GET`
- **Endpoint**: `/subscriptions/plans`
- **Access**: Public / Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "planId": "plan_pro_monthly",
      "name": "CricAuction Pro Monthly",
      "priceInr": 99,
      "billingCycle": "MONTHLY",
      "features": ["Ad-Free Experience", "Deep CricInsights", "H2H Faceoff Tool"]
    },
    {
      "planId": "plan_pro_annual",
      "name": "CricAuction Pro Annual",
      "priceInr": 599,
      "billingCycle": "ANNUAL",
      "discountPercent": 50,
      "features": ["Ad-Free", "Deep CricInsights", "Custom App Themes", "PDF Reports"]
    }
  ]
}
```

---

### API 213. Create Subscription Order (Payment Gateway)

- **Method**: `POST`
- **Endpoint**: `/subscriptions/orders`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "planId": "plan_pro_annual",
  "gateway": "RAZORPAY"
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "data": {
    "orderId": "order_rzp_984102",
    "amount": 59900,
    "currency": "INR",
    "gatewayKey": "rzp_live_key_xyz"
  }
}
```

---

### API 214. Verify Subscription Payment & Activate Pro

- **Method**: `POST`
- **Endpoint**: `/subscriptions/verify`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "orderId": "order_rzp_984102",
  "paymentId": "pay_984102",
  "signature": "signature_hash_xyz"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Welcome to CricAuction PRO!",
  "data": {
    "isPro": true,
    "proTier": "ANNUAL",
    "validUntil": "2027-11-02T10:00:00Z"
  }
}
```

---

### API 215. Get Current User Pro Membership Status

- **Method**: `GET`
- **Endpoint**: `/subscriptions/my-status`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "isPro": true,
    "validUntil": "2027-11-02T10:00:00Z",
    "featuresUnlocked": ["AD_FREE", "CRIC_INSIGHTS", "PDF_EXPORT", "PRO_CLUB"]
  }
}
```

---

### API 216. Cancel Pro Subscription Renewal

- **Method**: `POST`
- **Endpoint**: `/subscriptions/cancel`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Auto-renewal canceled. Access remains active until 2 Nov 2027."
}
```

---

### API 217. Payment Gateway Webhook Listener

- **Method**: `POST`
- **Endpoint**: `/subscriptions/webhooks/:gateway`
- **Access**: Public (Signed Gateway Webhook)
- **Description**: Handles asynchronous payment success, renewal charge, and failed billing events.
- **Response (200 OK)**:
```json
{ "status": "processed" }
```

---

## Module 32: White-Label App & Broadcast Graphic Tickers (6 APIs)

> **Domain Scope**: Custom branded league experience ("Your App" solution), custom subdomains, OBS/vMix broadcast graphics overlays, and embeddable live score widgets for club websites.

---

### API 218. Configure White-Label Tournament App Branding

- **Method**: `PUT`
- **Endpoint**: `/tournaments/:id/white-label`
- **Access**: Organizer
- **Request Payload**:
```json
{
  "appName": "Surat Premier League Official",
  "primaryColorHex": "#1E3A8A",
  "accentColorHex": "#F59E0B",
  "customDomain": "spl.cricauction.app",
  "exclusiveSponsorOnly": true
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Branding configuration saved",
  "data": {
    "portalUrl": "https://spl.cricauction.app",
    "theme": { "primary": "#1E3A8A", "accent": "#F59E0B" }
  }
}
```

---

### API 219. Get Live Broadcast Stream Overlay Configuration (OBS / vMix)

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/broadcast/overlay-config`
- **Access**: Organizer or Scorer
- **Description**: Yields browser source URLs for streaming tools (OBS, vMix, Wirecast) that automatically render real-time digital score tickers and graphic lower-thirds over live match video.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "browserSourceUrls": {
      "lowerThirdScorecard": "https://stream.cricauction.app/overlay/match_01/lower-third",
      "topTicker": "https://stream.cricauction.app/overlay/match_01/ticker",
      "wagonWheelGraphic": "https://stream.cricauction.app/overlay/match_01/wagon-wheel",
      "boundariesCelebration": "https://stream.cricauction.app/overlay/match_01/celebration"
    },
    "refreshIntervalMs": 500
  }
}
```

---

### API 220. Get Embeddable Web Scorecard Widget Code

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/embed-widget`
- **Access**: Organizer
- **Query Params**: `theme=dark|light&width=100%`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "iframeHtml": "<iframe src='https://cricauction.app/embed/tournament/tourn_spl_2026?theme=dark' width='100%' height='600' frameborder='0'></iframe>",
    "scriptTag": "<script src='https://cdn.cricauction.app/widget.js' data-tournament='tourn_spl_2026'></script>"
  }
}
```

---

### API 221. Trigger Live Broadcast Event Graphic (Fours, Sixes, Wicket)

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/broadcast/trigger-graphic`
- **Access**: Scorer or Stream Operator
- **Request Payload**:
```json
{
  "graphicType": "SIX_CELEBRATION",
  "sponsorLogoUrl": "https://cdn.cricauction.app/sponsors/spn_8492_logo.png",
  "durationSeconds": 5
}
```
- **Response (200 OK)**:
```json
{ "success": true, "message": "Broadcast overlay triggered" }
```

---

### API 222. Generate Comprehensive Match PDF Report

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/export/pdf`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "pdfDownloadUrl": "https://cdn.cricauction.app/reports/match_01_official_scorecard.pdf",
    "generatedAt": "2026-11-02T12:00:00Z"
  }
}
```

---

### API 223. Generate Complete Tournament Summary PDF Booklet

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/export/pdf-booklet`
- **Access**: Organizer
- **Description**: Generates an all-inclusive tournament yearbook with points tables, top scorers, MVP rankings, individual scorecards, and sponsor decks.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "bookletPdfUrl": "https://cdn.cricauction.app/reports/tourn_spl_2026_yearbook.pdf"
  }
}
```

---

## 3. Database Schema Extensions (New Entities Required)

To support Modules 22 through 32, the following **18 new database tables** must be provisioned via Flyway migrations:

```mermaid
erDiagram
    MATCHES ||--o{ MATCH_DELIVERIES : contains
    MATCH_DELIVERIES ||--o| DELIVERY_COORDINATES : tracks
    MATCHES ||--o| MATCH_TOSS : records
    MATCHES ||--o{ MATCH_LINEUPS : fields
    MATCHES ||--o| MATCH_DLS_STATE : computes
    MATCHES ||--o{ MATCH_PARTNERSHIPS : breaks
    MATCHES ||--o{ MATCH_OFFICIALS : assigns
    TOURNAMENTS ||--o{ TOURNAMENT_GROUPS : organizes
    TOURNAMENTS ||--o{ TOURNAMENT_SPONSORS : displays
    TEAMS ||--o{ MATCH_ATTENDANCE : surveys
    USERS ||--o| PRO_SUBSCRIPTIONS : subscribes
```

| Table Name | Primary Purpose | Associated Module |
|:---|:---|:---:|
| `match_toss` | Records virtual coin flip call, outcome, choice, pitch & weather | 22 |
| `match_lineups` | Locks 11 playing members, 4 subs, captain, keeper, and guest players | 22 |
| `match_deliveries` | High-frequency ACID ball-by-ball logs with extras, dismissals, and speed | 23 |
| `delivery_coordinates` | Wagon wheel angles (0-360°), distance, zone, pitch map (x, y) coordinates | 23, 25 |
| `match_dls_state` | Overs lost, resources percentage available, and live par scores | 24 |
| `super_over_innings` | Independent single-over eliminator records and scorecards | 24 |
| `match_partnerships` | Per-wicket partnership runs, balls faced, and contribution shares | 25 |
| `match_officials` | Umpire, scorer, and commentator assignments to fixtures | 26 |
| `official_reports` | Post-match pitch rating, outfield condition, and fair play points | 26 |
| `tournament_groups` | Multi-stage division groupings (Pool A, Pool B, Super 8s) | 27 |
| `playoff_brackets` | Bracket tree linking qualifiers, eliminators, and finals | 27 |
| `tournament_milestones` | Aggregated boundary count (4s, 6s), centuries, hat-tricks, maiden overs | 28 |
| `tournament_sponsors` | Sponsor decks, title/associate tiers, and banner URL assets | 29 |
| `sponsor_analytics` | Impression and click counter logs per match placement | 29 |
| `match_attendance` | Pre-match player RSVP records (Available, Unavailable, Tentative) | 30 |
| `pro_subscriptions` | CricAuction Pro membership records, expiration dates, gateway orders | 31 |
| `white_label_configs` | Custom domain, app colors, and custom tournament branding settings | 32 |
| `broadcast_overlay_tokens`| Security tokens for OBS/vMix browser graphic sources | 32 |

---

## 4. Master Consolidated Platform Status

With the addition of this document, the complete CricAuction specification landscape consists of:

| Specification Document | Module Range | REST API Count | Real-Time Events |
|:---|:---:|:---:|:---:|
| **1. Base Architecture** ([`cricauction-api-specification.md`](./cricauction-api-specification.md)) | Modules 1–9 | **62 APIs** | 8 WebSocket Events (Auction) |
| **2. Community Features** ([`cricauction-community-features-api-specification.md`](./cricauction-community-features-api-specification.md)) | Modules 10–21 | **85 APIs** | 6 WebSocket Events (Chat) |
| **3. Core Cricket & Pro** (*This Document*) | Modules 22–32 | **76 APIs** | 6 WebSocket Events (Scoring) |
| **Complete System Total** | **32 Modules** | **223 APIs** | **20 WebSocket Events** |

