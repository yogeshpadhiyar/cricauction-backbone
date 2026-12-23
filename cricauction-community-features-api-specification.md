# CricAuction — Community & Social Features API Specification
### Inspired by CricHeroes Community Platform

> **Document Version**: 1.0.0  
> **Created**: 2026-11-01  
> **Base URL**: `https://api.cricauction.app/api/v1`  
> **WebSocket Gateway**: `wss://api.cricauction.app/ws/v1`  
> **Auth**: Bearer JWT Token — `Authorization: Bearer <JWT_ACCESS_TOKEN>`

---

## Overview

This document specifies **all new modules and REST API endpoints** required to implement CricHeroes-inspired community and social features into the CricAuction platform. These features are **not present** in the existing 62-endpoint specification ([cricauction-api-specification.md](./cricauction-api-specification.md)) and represent the next generation of engagement capabilities.

---

## Gap Analysis: CricHeroes vs CricAuction

```mermaid
flowchart LR
    subgraph EXISTING["✅ Existing CricAuction (62 APIs)"]
        A1[Authentication & OTP]
        A2[Basic User Profile]
        A3[Tournament Management]
        A4[Team & Captain Mgmt]
        A5[Player Registration]
        A6[Live Auction Engine]
        A7[Fixtures & Scoring]
        A8[Push Notifications]
    end

    subgraph NEW["🆕 New Community Features (This Document)"]
        B1[Social Follow & Feed]
        B2[Player Career Stats & CricInsights]
        B3[Badges & Awards System]
        B4[Leaderboards — City/State/National]
        B5[Community Classifieds — Looking For]
        B6[Ground & Venue Directory]
        B7[Direct Messaging — DM]
        B8[Cricket Marketplace]
        B9[Live Match Streaming]
        B10[AI Highlights & Sharing]
        B11[Cheer & Reactions]
        B12[Search & Discovery]
    end

    EXISTING --> NEW
```

### Summary of Missing Modules

| # | Feature Module | CricHeroes Equivalent | Priority |
|:---:|:---|:---|:---:|
| **10** | Social Follow System & Activity Feed | Social Network / Follow | 🔴 High |
| **11** | Player Career Stats & CricInsights Analytics | Player Profile Stats | 🔴 High |
| **12** | Badges & Awards | Achievements & Badges | 🔴 High |
| **13** | Leaderboards (City / State / National) | Local & Global Leaderboards | 🔴 High |
| **14** | Community Classifieds ("Looking For") | Ecosystem / Classifieds | 🔴 High |
| **15** | Ground & Venue Directory | Grounds & Turf Booking | 🟡 Medium |
| **16** | In-App Direct Messaging (DM) | CricHeroes DM | 🟡 Medium |
| **17** | Cricket Gear Marketplace | Buy & Sell Cricket Gear | 🟡 Medium |
| **18** | Live Match Streaming | Live Streaming | 🟢 Low |
| **19** | AI Highlights & Social Sharing | AI Highlights | 🟢 Low |
| **20** | Cheer, Reactions & Comments | Cheer for Players | 🟡 Medium |
| **21** | Search & Discovery | Find & Connect | 🔴 High |

**Total New Endpoints**: **89 REST APIs + 6 WebSocket Events**

---

## Global Conventions (Inherited)

All new endpoints follow the same conventions as the base specification:

- **Standard Response Envelope**:
```json
{
  "success": true,
  "message": "Action completed successfully",
  "data": {},
  "timestamp": "2026-11-01T06:56:14Z"
}
```

- **Pagination Envelope** (for list endpoints):
```json
{
  "success": true,
  "data": {
    "items": [],
    "pagination": {
      "page": 1,
      "limit": 20,
      "total": 240,
      "totalPages": 12,
      "hasNext": true
    }
  }
}
```

- **Standard Error Envelope**:
```json
{
  "success": false,
  "error": {
    "code": "NOT_FOUND",
    "message": "Resource not found.",
    "details": []
  },
  "timestamp": "2026-11-01T06:56:14Z"
}
```

---

## Module 10: Social Follow System & Activity Feed (10 APIs)

> **Domain Scope**: User social graph (follow/unfollow), activity feed with match highlights, auction results, milestone posts, and cheer interactions.  
> **Status**: 🔴 **PLANNED — HIGH PRIORITY**

```mermaid
flowchart TD
    User -->|follows| OtherUser
    OtherUser -->|triggers| Events["Match Scores, Sold in Auction,\nBadge Earned, Tournament Won"]
    Events -->|aggregates into| Feed["Activity Feed"]
    Feed -->|displayed on| Home["Home / Feed Screen"]
    User -->|can Cheer / Comment| Post["Feed Post / Card"]
```

---

### API 63. Follow a User

- **Method**: `POST`
- **Endpoint**: `/social/follow`
- **Access**: Authenticated
- **Description**: Follow another user (player, captain, organizer) to get their activity on your feed.
- **Request Payload**:
```json
{
  "targetUserId": "usr_112233"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "You are now following Rahul Patel",
  "data": {
    "followedUserId": "usr_112233",
    "followedUserName": "Rahul Patel",
    "isFollowing": true
  }
}
```

---

### API 64. Unfollow a User

- **Method**: `DELETE`
- **Endpoint**: `/social/follow/:targetUserId`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Unfollowed successfully",
  "data": {
    "followedUserId": "usr_112233",
    "isFollowing": false
  }
}
```

---

### API 65. Get My Followers List

- **Method**: `GET`
- **Endpoint**: `/social/followers`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=20&search=rahul`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "userId": "usr_112233",
        "fullName": "Rahul Patel",
        "profilePhoto": "https://cdn.cricauction.app/avatars/usr_112233.jpg",
        "city": "Surat",
        "role": "Batsman",
        "isFollowingBack": true,
        "followedSince": "2026-10-01T10:00:00Z"
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 48, "hasNext": true }
  }
}
```

---

### API 66. Get My Following List

- **Method**: `GET`
- **Endpoint**: `/social/following`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=20&search=rahul`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "userId": "usr_445566",
        "fullName": "Vivek Joshi",
        "profilePhoto": "https://cdn.cricauction.app/avatars/usr_445566.jpg",
        "city": "Surat",
        "role": "Bowler",
        "isFollowingBack": false
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 30, "hasNext": false }
  }
}
```

---

### API 67. Get Activity Feed (Home Feed)

- **Method**: `GET`
- **Endpoint**: `/feed`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=20&type=all|match|auction|badge|tournament`
- **Description**: Returns aggregated feed of activities from followed users, your own achievements, and local cricket community events.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "feedId": "feed_001",
        "type": "MATCH_PERFORMANCE",
        "actor": {
          "userId": "usr_112233",
          "name": "Rahul Patel",
          "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg"
        },
        "content": {
          "title": "Rahul Patel scored 94* off 48 balls!",
          "subtitle": "Surat Premier League — Surat Strikers vs City Warriors",
          "matchId": "match_01",
          "tournamentId": "tourn_spl_2026",
          "highlightImageUrl": "https://cdn.cricauction.app/highlights/match_01_rahul.jpg"
        },
        "cheersCount": 32,
        "commentsCount": 5,
        "hasUserCheered": false,
        "createdAt": "2026-10-28T16:45:00Z"
      },
      {
        "feedId": "feed_002",
        "type": "AUCTION_SOLD",
        "actor": {
          "userId": "usr_778899",
          "name": "Hardik Shah",
          "photo": "https://cdn.cricauction.app/avatars/usr_778899.jpg"
        },
        "content": {
          "title": "Hardik Shah SOLD for ₹85,000!",
          "subtitle": "Purchased by Surat Strikers in Diamond City Cup 2026",
          "teamName": "Surat Strikers",
          "soldPrice": 85000,
          "tournamentId": "tourn_dcc_2026"
        },
        "cheersCount": 15,
        "commentsCount": 2,
        "hasUserCheered": true,
        "createdAt": "2026-10-27T19:12:00Z"
      },
      {
        "feedId": "feed_003",
        "type": "BADGE_EARNED",
        "actor": {
          "userId": "usr_112233",
          "name": "Rahul Patel",
          "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg"
        },
        "content": {
          "title": "Rahul Patel earned the 'Century King' badge!",
          "badgeId": "badge_century_king",
          "badgeName": "Century King",
          "badgeIcon": "https://cdn.cricauction.app/badges/century_king.png"
        },
        "cheersCount": 55,
        "commentsCount": 8,
        "hasUserCheered": false,
        "createdAt": "2026-10-28T17:00:00Z"
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 120, "hasNext": true }
  }
}
```

---

### API 68. Cheer a Feed Post

- **Method**: `POST`
- **Endpoint**: `/feed/:feedId/cheer`
- **Access**: Authenticated
- **Description**: Adds a cheer (like) to a feed post (match performance, badge, sold event, etc.)
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "feedId": "feed_001",
    "hasUserCheered": true,
    "cheersCount": 33
  }
}
```

---

### API 69. Uncheer a Feed Post

- **Method**: `DELETE`
- **Endpoint**: `/feed/:feedId/cheer`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "feedId": "feed_001",
    "hasUserCheered": false,
    "cheersCount": 32
  }
}
```

---

### API 70. Add Comment on Feed Post

- **Method**: `POST`
- **Endpoint**: `/feed/:feedId/comments`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "text": "What a knock Rahul! 🔥"
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "data": {
    "commentId": "cmt_88991",
    "text": "What a knock Rahul! 🔥",
    "author": {
      "userId": "usr_948214",
      "name": "Hardik Patel",
      "photo": "https://cdn.cricauction.app/avatars/usr_948214.jpg"
    },
    "createdAt": "2026-10-28T17:30:00Z"
  }
}
```

---

### API 71. List Comments on Feed Post

- **Method**: `GET`
- **Endpoint**: `/feed/:feedId/comments`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "commentId": "cmt_88991",
        "text": "What a knock Rahul! 🔥",
        "author": {
          "userId": "usr_948214",
          "name": "Hardik Patel",
          "photo": "https://cdn.cricauction.app/avatars/usr_948214.jpg"
        },
        "createdAt": "2026-10-28T17:30:00Z"
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 5, "hasNext": false }
  }
}
```

---

### API 72. Get a User's Public Profile & Social Summary

- **Method**: `GET`
- **Endpoint**: `/users/:userId/public-profile`
- **Access**: Authenticated
- **Description**: Returns another user's public cricket profile, follower/following counts, recent activity, and badges.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "userId": "usr_112233",
    "fullName": "Rahul Patel",
    "profilePhoto": "https://cdn.cricauction.app/avatars/usr_112233.jpg",
    "city": "Surat, Gujarat",
    "playingRole": "Batsman",
    "battingStyle": "Right-hand bat",
    "bowlingStyle": "Right-arm medium",
    "jerseyNumber": 18,
    "bio": "Opening batsman. Love pressure situations.",
    "isFollowing": false,
    "isFollowedByThem": true,
    "followersCount": 142,
    "followingCount": 58,
    "tournamentsPlayed": 12,
    "recentBadges": [
      { "badgeId": "badge_century_king", "name": "Century King", "icon": "https://cdn.cricauction.app/badges/century_king.png" }
    ],
    "careerHighlights": {
      "highestScore": 94,
      "totalRuns": 2480,
      "wickets": 12
    }
  }
}
```

---

## Module 11: Player Career Stats & CricInsights Analytics (8 APIs)

> **Domain Scope**: Ball-by-ball match data aggregation into professional-grade career statistics — batting, bowling, fielding, MVP points, and advanced insights such as wagon wheels and run-rate graphs.  
> **Status**: 🔴 **PLANNED — HIGH PRIORITY**

---

### API 73. Get Player Career Batting Statistics

- **Method**: `GET`
- **Endpoint**: `/players/:userId/stats/batting`
- **Access**: Authenticated
- **Query Params**: `period=all|last30days|last6months|thisYear&format=T20|T10|ODI|all`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "userId": "usr_112233",
    "playerName": "Rahul Patel",
    "format": "T20",
    "period": "all",
    "battingStats": {
      "matches": 48,
      "innings": 45,
      "notOuts": 8,
      "runs": 2480,
      "highestScore": 94,
      "average": 67.02,
      "strikeRate": 142.5,
      "hundreds": 0,
      "fifties": 18,
      "thirties": 10,
      "fours": 210,
      "sixes": 88,
      "ducks": 2,
      "dismissalTypes": {
        "bowled": 8,
        "caught": 20,
        "runOut": 5,
        "lbw": 2,
        "stumped": 2,
        "notOut": 8
      }
    },
    "formLast5Innings": [94, 0, 45, 67, 23],
    "mvpPoints": 1280
  }
}
```

---

### API 74. Get Player Career Bowling Statistics

- **Method**: `GET`
- **Endpoint**: `/players/:userId/stats/bowling`
- **Access**: Authenticated
- **Query Params**: `period=all|last30days|last6months|thisYear&format=T20|T10|ODI|all`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "userId": "usr_112233",
    "playerName": "Rahul Patel",
    "format": "T20",
    "period": "all",
    "bowlingStats": {
      "matches": 48,
      "innings": 30,
      "overs": 84.2,
      "maidens": 4,
      "runs": 610,
      "wickets": 28,
      "bestInnings": "4/18",
      "average": 21.78,
      "economy": 7.24,
      "strikeRate": 18.0,
      "fourWicketHauls": 2,
      "fiveWicketHauls": 0,
      "widesBowled": 14,
      "noballs": 5
    }
  }
}
```

---

### API 75. Get Player Career Fielding Statistics

- **Method**: `GET`
- **Endpoint**: `/players/:userId/stats/fielding`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "userId": "usr_112233",
    "playerName": "Rahul Patel",
    "fieldingStats": {
      "catches": 22,
      "runOuts": 8,
      "stumpings": 0,
      "directHits": 5,
      "droppedCatches": 3
    }
  }
}
```

---

### API 76. Get Player MVP Points & Ranking

- **Method**: `GET`
- **Endpoint**: `/players/:userId/mvp`
- **Access**: Authenticated
- **Query Params**: `scope=city|state|national&city=surat`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "userId": "usr_112233",
    "playerName": "Rahul Patel",
    "mvpPoints": 1280,
    "rankings": {
      "city": { "rank": 3, "city": "Surat", "totalPlayers": 840 },
      "state": { "rank": 42, "state": "Gujarat", "totalPlayers": 9200 },
      "national": { "rank": 1850, "totalPlayers": 210000 }
    },
    "pointsBreakdown": {
      "battingPoints": 920,
      "bowlingPoints": 280,
      "fieldingPoints": 80
    }
  }
}
```

---

### API 77. Get Player Match-by-Match Performance History

- **Method**: `GET`
- **Endpoint**: `/players/:userId/stats/match-history`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=10&format=T20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "matchId": "match_01",
        "tournamentName": "Surat Premier League",
        "date": "2026-10-28",
        "team": "Surat Strikers",
        "opponent": "City Warriors",
        "batting": { "runs": 94, "balls": 48, "fours": 9, "sixes": 4, "isNotOut": true },
        "bowling": { "overs": 2, "wickets": 0, "runs": 18 },
        "mvpPoints": 68,
        "result": "WON"
      }
    ],
    "pagination": { "page": 1, "limit": 10, "total": 48, "hasNext": true }
  }
}
```

---

### API 78. Get Player CricInsights — Form & Trend Analysis

- **Method**: `GET`
- **Endpoint**: `/players/:userId/insights`
- **Access**: Authenticated
- **Query Params**: `period=last10matches|last30days|last6months`
- **Description**: Returns aggregated trend data for analytics visualizations — Wagon Wheel, scoring zones, dismissal analysis.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "userId": "usr_112233",
    "period": "last10matches",
    "formSummary": {
      "trend": "UP",
      "recentAverage": 54.2,
      "careerAverage": 67.02,
      "formIndicator": "In Form"
    },
    "scoringZones": {
      "onSide": 42,
      "offSide": 35,
      "straight": 23
    },
    "dismissalPattern": {
      "offSpin": 3,
      "pace": 2,
      "leftArmSpin": 1
    },
    "runRateProgression": [
      { "over": 1, "cumulativeRuns": 8 },
      { "over": 2, "cumulativeRuns": 19 },
      { "over": 6, "cumulativeRuns": 62 }
    ],
    "powerplayAvg": 38.5,
    "deathOversAvg": 22.1
  }
}
```

---

### API 79. Get Player's Tournament Participation History

- **Method**: `GET`
- **Endpoint**: `/players/:userId/tournaments`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "tournamentId": "tourn_spl_2026",
        "name": "Surat Premier League 2026",
        "format": "T20",
        "team": "Surat Strikers",
        "soldPrice": 85000,
        "status": "SOLD",
        "matchesPlayed": 5,
        "runs": 234,
        "wickets": 4,
        "mvpPoints": 320
      }
    ],
    "pagination": { "page": 1, "limit": 10, "total": 12, "hasNext": true }
  }
}
```

---

### API 80. Get Scorecard Sharing Card (Milestone Graphic)

- **Method**: `GET`
- **Endpoint**: `/players/:userId/share-card`
- **Access**: Authenticated
- **Query Params**: `matchId=match_01`
- **Description**: Generates a shareable scorecard graphic URL (like CricHeroes milestone share cards for WhatsApp/Instagram).
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "shareCardUrl": "https://cdn.cricauction.app/share-cards/usr_112233_match_01.png",
    "deepLink": "https://cricauction.app/match/match_01/performance/usr_112233",
    "expiresAt": "2026-11-07T06:56:14Z"
  }
}
```

---

## Module 12: Badges & Awards System (6 APIs)

> **Domain Scope**: Gamification layer — automatic badge awarding based on match milestones, auction events, and career achievements. Displayed on profiles and activity feeds.  
> **Status**: 🔴 **PLANNED — HIGH PRIORITY**

---

### API 81. List All Available Badges

- **Method**: `GET`
- **Endpoint**: `/badges`
- **Access**: Authenticated
- **Query Params**: `category=batting|bowling|fielding|auction|tournament|social`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "badgeId": "badge_century_king",
      "name": "Century King",
      "description": "Score 100+ runs in a single innings.",
      "category": "batting",
      "icon": "https://cdn.cricauction.app/badges/century_king.png",
      "rarity": "RARE",
      "earnedCount": 142
    },
    {
      "badgeId": "badge_hat_trick",
      "name": "Hat-Trick Hero",
      "description": "Take 3 wickets in 3 consecutive balls.",
      "category": "bowling",
      "icon": "https://cdn.cricauction.app/badges/hat_trick.png",
      "rarity": "EPIC",
      "earnedCount": 28
    },
    {
      "badgeId": "badge_auction_star",
      "name": "Auction Star",
      "description": "Sold for 5x or more your base price at auction.",
      "category": "auction",
      "icon": "https://cdn.cricauction.app/badges/auction_star.png",
      "rarity": "UNCOMMON",
      "earnedCount": 384
    },
    {
      "badgeId": "badge_iron_man",
      "name": "Iron Man",
      "description": "Play 50+ matches on the platform.",
      "category": "tournament",
      "icon": "https://cdn.cricauction.app/badges/iron_man.png",
      "rarity": "COMMON",
      "earnedCount": 910
    }
  ]
}
```

---

### API 82. Get My Earned Badges

- **Method**: `GET`
- **Endpoint**: `/users/badges`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "totalEarned": 8,
    "showcasedBadges": ["badge_auction_star", "badge_iron_man"],
    "badges": [
      {
        "badgeId": "badge_auction_star",
        "name": "Auction Star",
        "icon": "https://cdn.cricauction.app/badges/auction_star.png",
        "earnedAt": "2026-08-28T21:00:00Z",
        "trigger": "Sold for ₹85,000 against base price of ₹5,000 in SPL 2026",
        "isShowcased": true
      }
    ]
  }
}
```

---

### API 83. Get Another User's Badges

- **Method**: `GET`
- **Endpoint**: `/users/:userId/badges`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "userId": "usr_112233",
    "playerName": "Rahul Patel",
    "totalEarned": 12,
    "badges": [
      {
        "badgeId": "badge_century_king",
        "name": "Century King",
        "icon": "https://cdn.cricauction.app/badges/century_king.png",
        "earnedAt": "2026-10-28T16:45:00Z",
        "isShowcased": true
      }
    ]
  }
}
```

---

### API 84. Set Badge Showcase (Pin Badges to Profile)

- **Method**: `PUT`
- **Endpoint**: `/users/badges/showcase`
- **Access**: Authenticated
- **Description**: Player selects up to 3 badges to showcase prominently on their public profile.
- **Request Payload**:
```json
{
  "showcasedBadgeIds": ["badge_century_king", "badge_auction_star", "badge_iron_man"]
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Badge showcase updated",
  "data": {
    "showcasedBadges": ["badge_century_king", "badge_auction_star", "badge_iron_man"]
  }
}
```

---

### API 85. Trigger Badge Evaluation (Internal / Event-Driven)

- **Method**: `POST`
- **Endpoint**: `/internal/badges/evaluate`
- **Access**: Internal Service (Machine-to-Machine)
- **Description**: Called internally after match scoring, auction sold events, or profile milestones to evaluate and auto-award badges.
- **Request Payload**:
```json
{
  "userId": "usr_112233",
  "event": "MATCH_COMPLETED",
  "context": {
    "matchId": "match_01",
    "runs": 94,
    "wickets": 2,
    "catches": 1
  }
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "newBadgesAwarded": [
      { "badgeId": "badge_top_scorer", "name": "Top Scorer" }
    ],
    "totalBadgesNow": 9
  }
}
```

---

### API 86. Get Awards (Leaderboard-Based Recognition)

- **Method**: `GET`
- **Endpoint**: `/awards`
- **Access**: Authenticated
- **Query Params**: `period=monthly|seasonal|annual&scope=city|state|national&city=surat`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "period": "monthly",
    "scope": "city",
    "city": "Surat",
    "awards": [
      {
        "category": "Best Batsman",
        "winner": {
          "userId": "usr_112233",
          "name": "Rahul Patel",
          "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg",
          "value": "482 runs in Oct 2026",
          "mvpPoints": 1280
        }
      },
      {
        "category": "Best Bowler",
        "winner": {
          "userId": "usr_445566",
          "name": "Vivek Joshi",
          "photo": "https://cdn.cricauction.app/avatars/usr_445566.jpg",
          "value": "18 wickets in Oct 2026",
          "mvpPoints": 980
        }
      }
    ]
  }
}
```

---

## Module 13: Leaderboards — City / State / National (5 APIs)

> **Domain Scope**: Geographic ranking of players and teams based on MVP points, runs, wickets, and tournament wins. Drives competitive engagement.  
> **Status**: 🔴 **PLANNED — HIGH PRIORITY**

---

### API 87. Get Player Batting Leaderboard

- **Method**: `GET`
- **Endpoint**: `/leaderboards/batting`
- **Access**: Authenticated
- **Query Params**: `scope=city|state|national&city=surat&state=gujarat&format=T20&period=all|thisMonth|thisYear&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "scope": "city",
    "city": "Surat",
    "format": "T20",
    "period": "thisMonth",
    "myRank": 3,
    "items": [
      {
        "rank": 1,
        "userId": "usr_334455",
        "name": "Prateek Shah",
        "photo": "https://cdn.cricauction.app/avatars/usr_334455.jpg",
        "city": "Surat",
        "runs": 520,
        "average": 74.28,
        "strikeRate": 155.0,
        "matches": 8,
        "mvpPoints": 1480,
        "isMe": false
      },
      {
        "rank": 3,
        "userId": "usr_112233",
        "name": "Rahul Patel",
        "runs": 482,
        "average": 67.02,
        "strikeRate": 142.5,
        "matches": 8,
        "mvpPoints": 1280,
        "isMe": true
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 840, "hasNext": true }
  }
}
```

---

### API 88. Get Player Bowling Leaderboard

- **Method**: `GET`
- **Endpoint**: `/leaderboards/bowling`
- **Access**: Authenticated
- **Query Params**: `scope=city|state|national&city=surat&format=T20&period=thisMonth&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "scope": "city",
    "city": "Surat",
    "myRank": 12,
    "items": [
      {
        "rank": 1,
        "userId": "usr_445566",
        "name": "Vivek Joshi",
        "photo": "https://cdn.cricauction.app/avatars/usr_445566.jpg",
        "wickets": 18,
        "economy": 5.8,
        "average": 14.2,
        "matches": 8,
        "mvpPoints": 980,
        "isMe": false
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 620, "hasNext": true }
  }
}
```

---

### API 89. Get Overall MVP Leaderboard

- **Method**: `GET`
- **Endpoint**: `/leaderboards/mvp`
- **Access**: Authenticated
- **Query Params**: `scope=city|state|national&city=surat&period=thisMonth&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "scope": "city",
    "city": "Surat",
    "myRank": 3,
    "items": [
      {
        "rank": 1,
        "userId": "usr_334455",
        "name": "Prateek Shah",
        "photo": "https://cdn.cricauction.app/avatars/usr_334455.jpg",
        "mvpPoints": 1480,
        "battingRuns": 520,
        "wickets": 8,
        "matches": 8,
        "isMe": false
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 840, "hasNext": true }
  }
}
```

---

### API 90. Get Team Tournament Leaderboard

- **Method**: `GET`
- **Endpoint**: `/leaderboards/teams`
- **Access**: Authenticated
- **Query Params**: `scope=city|state|national&city=surat&period=thisYear&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "scope": "city",
    "city": "Surat",
    "items": [
      {
        "rank": 1,
        "teamId": "team_surat_strikers",
        "teamName": "Surat Strikers",
        "logo": "https://cdn.cricauction.app/teams/surat_strikers.png",
        "tournamentsWon": 3,
        "matchesWon": 18,
        "matchesPlayed": 22,
        "winPercentage": 81.8,
        "totalMvpPoints": 4820
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 120, "hasNext": true }
  }
}
```

---

### API 91. Get Auction Price Leaderboard (Top Sold Players)

- **Method**: `GET`
- **Endpoint**: `/leaderboards/auction`
- **Access**: Authenticated
- **Query Params**: `scope=city|state|national&city=surat&period=thisYear&page=1&limit=20`
- **Description**: Ranks players by highest auction sale price — a unique CricAuction-native leaderboard.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "scope": "city",
    "city": "Surat",
    "period": "thisYear",
    "items": [
      {
        "rank": 1,
        "userId": "usr_778899",
        "name": "Hardik Shah",
        "photo": "https://cdn.cricauction.app/avatars/usr_778899.jpg",
        "highestSoldPrice": 185000,
        "basePrice": 5000,
        "multiplier": 37.0,
        "boughtByTeam": "Surat Strikers",
        "tournamentName": "Diamond City Cup 2026"
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 280, "hasNext": true }
  }
}
```

---

## Module 14: Community Classifieds — "Looking For" (12 APIs)

> **Domain Scope**: Classifieds board for players looking for teams, teams looking for players, organizers looking for teams, and service providers (umpires, coaches, ground owners) listing availability.  
> **Status**: 🔴 **PLANNED — HIGH PRIORITY**

```mermaid
flowchart TD
    Post["Create Classifieds Post"]
    Post --> T1["PLAYER_LOOKING_FOR_TEAM\n(Player wants to join a team)"]
    Post --> T2["TEAM_LOOKING_FOR_PLAYER\n(Team needs specific role)"]
    Post --> T3["TOURNAMENT_LOOKING_FOR_TEAMS\n(Organizer seeking team entries)"]
    Post --> T4["UMPIRE_AVAILABLE\n(Match official listing)"]
    Post --> T5["COACH_AVAILABLE\n(Academy / coaching listing)"]
    Post --> T6["OPPONENT_WANTED\n(Team seeking weekend match)"]

    T1 & T2 & T3 & T4 & T5 & T6 --> Feed["Community Classifieds Feed"]
    Feed --> Search["Search & Filter"]
    Feed --> Respond["Respond / Express Interest"]
```

---

### API 92. Create a Classifieds Post

- **Method**: `POST`
- **Endpoint**: `/classifieds`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "type": "PLAYER_LOOKING_FOR_TEAM",
  "title": "Opening Batsman Looking for T20 Team — Surat",
  "description": "Right-hand opening batsman with 5+ years experience. Available for weekend matches and tournaments.",
  "city": "Surat",
  "state": "Gujarat",
  "format": "T20",
  "playerRole": "Batsman",
  "availability": "Weekends",
  "contactPreference": "IN_APP",
  "expiresAt": "2026-11-30"
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Classifieds post published",
  "data": {
    "postId": "clf_001",
    "type": "PLAYER_LOOKING_FOR_TEAM",
    "status": "ACTIVE",
    "expiresAt": "2026-11-30"
  }
}
```

**Supported `type` values:**

| Type | Description |
|:---|:---|
| `PLAYER_LOOKING_FOR_TEAM` | A player seeking a team to join |
| `TEAM_LOOKING_FOR_PLAYER` | A team seeking players for specific roles |
| `TOURNAMENT_LOOKING_FOR_TEAMS` | An organizer seeking team registrations |
| `OPPONENT_WANTED` | A team seeking a match opponent |
| `UMPIRE_AVAILABLE` | A match official listing their availability |
| `COACH_AVAILABLE` | A coach/academy listing their services |
| `SCORER_AVAILABLE` | A scorer listing their availability |

---

### API 93. List Classifieds Posts (Community Feed)

- **Method**: `GET`
- **Endpoint**: `/classifieds`
- **Access**: Authenticated
- **Query Params**: `type=PLAYER_LOOKING_FOR_TEAM|TEAM_LOOKING_FOR_PLAYER|...&city=surat&state=gujarat&format=T20&playerRole=Batsman&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "postId": "clf_001",
        "type": "PLAYER_LOOKING_FOR_TEAM",
        "title": "Opening Batsman Looking for T20 Team — Surat",
        "description": "Right-hand opening batsman with 5+ years experience.",
        "city": "Surat",
        "format": "T20",
        "playerRole": "Batsman",
        "availability": "Weekends",
        "author": {
          "userId": "usr_112233",
          "name": "Rahul Patel",
          "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg",
          "careerStats": { "runs": 2480, "average": 67.02 }
        },
        "responsesCount": 3,
        "postedAt": "2026-11-01T10:00:00Z",
        "expiresAt": "2026-11-30"
      },
      {
        "postId": "clf_002",
        "type": "TEAM_LOOKING_FOR_PLAYER",
        "title": "Surat Strikers need a Fast Bowler for upcoming league",
        "description": "Looking for an experienced right-arm pacer for weekend T20 league. Budget: ₹5,000 signing fee.",
        "city": "Surat",
        "format": "T20",
        "playerRole": "Bowler",
        "author": {
          "userId": "usr_948214",
          "name": "Hardik Patel (Captain)",
          "photo": "https://cdn.cricauction.app/avatars/usr_948214.jpg"
        },
        "responsesCount": 7,
        "postedAt": "2026-11-01T08:30:00Z",
        "expiresAt": "2026-11-15"
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 85, "hasNext": true }
  }
}
```

---

### API 94. Get Classifieds Post Detail

- **Method**: `GET`
- **Endpoint**: `/classifieds/:postId`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "postId": "clf_001",
    "type": "PLAYER_LOOKING_FOR_TEAM",
    "title": "Opening Batsman Looking for T20 Team — Surat",
    "description": "Right-hand opening batsman with 5+ years experience. Available for weekend matches and tournaments.",
    "city": "Surat",
    "state": "Gujarat",
    "format": "T20",
    "playerRole": "Batsman",
    "availability": "Weekends",
    "contactPreference": "IN_APP",
    "author": {
      "userId": "usr_112233",
      "name": "Rahul Patel",
      "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg",
      "battingStyle": "Right-hand bat",
      "bowlingStyle": "Right-arm medium",
      "careerStats": {
        "runs": 2480,
        "average": 67.02,
        "strikeRate": 142.5,
        "highestScore": 94,
        "wickets": 28
      }
    },
    "status": "ACTIVE",
    "responsesCount": 3,
    "postedAt": "2026-11-01T10:00:00Z",
    "expiresAt": "2026-11-30"
  }
}
```

---

### API 95. Respond / Express Interest to a Classifieds Post

- **Method**: `POST`
- **Endpoint**: `/classifieds/:postId/respond`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "message": "Hi, I'm interested! I've played 20+ T20 matches and bowl right-arm off-spin at 6.2 economy."
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Your interest has been sent to the poster",
  "data": {
    "responseId": "clf_resp_001",
    "postId": "clf_001",
    "status": "SENT"
  }
}
```

---

### API 96. List My Classifieds Posts

- **Method**: `GET`
- **Endpoint**: `/classifieds/my-posts`
- **Access**: Authenticated
- **Query Params**: `status=ACTIVE|EXPIRED|CLOSED&page=1&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "postId": "clf_001",
        "title": "Opening Batsman Looking for T20 Team — Surat",
        "type": "PLAYER_LOOKING_FOR_TEAM",
        "status": "ACTIVE",
        "responsesCount": 3,
        "postedAt": "2026-11-01T10:00:00Z",
        "expiresAt": "2026-11-30"
      }
    ],
    "pagination": { "page": 1, "limit": 10, "total": 4, "hasNext": false }
  }
}
```

---

### API 97. List Responses Received for My Post

- **Method**: `GET`
- **Endpoint**: `/classifieds/:postId/responses`
- **Access**: Authenticated (Post Author Only)
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "postId": "clf_001",
    "responses": [
      {
        "responseId": "clf_resp_002",
        "responder": {
          "userId": "usr_445566",
          "name": "Vivek Joshi",
          "photo": "https://cdn.cricauction.app/avatars/usr_445566.jpg",
          "playingRole": "Bowler",
          "city": "Surat"
        },
        "message": "Hi, I'm interested! I bowl right-arm off-spin at 6.2 economy.",
        "respondedAt": "2026-11-01T12:00:00Z",
        "status": "UNREAD"
      }
    ]
  }
}
```

---

### API 98. Update / Edit Classifieds Post

- **Method**: `PATCH`
- **Endpoint**: `/classifieds/:postId`
- **Access**: Authenticated (Author Only)
- **Request Payload**:
```json
{
  "description": "Updated description — also available for Tuesdays.",
  "expiresAt": "2026-12-15"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Classifieds post updated"
}
```

---

### API 99. Close / Delete a Classifieds Post

- **Method**: `DELETE`
- **Endpoint**: `/classifieds/:postId`
- **Access**: Authenticated (Author Only)
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Classifieds post closed and removed"
}
```

---

### API 100. Report a Classifieds Post (Spam/Abuse)

- **Method**: `POST`
- **Endpoint**: `/classifieds/:postId/report`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "reason": "SPAM",
  "description": "This post is duplicated 5 times."
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Report submitted. Our team will review it."
}
```

---

### API 101. Get Classifieds Statistics (For Admin Dashboard)

- **Method**: `GET`
- **Endpoint**: `/admin/classifieds/stats`
- **Access**: Admin
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "totalActivePosts": 284,
    "byType": {
      "PLAYER_LOOKING_FOR_TEAM": 120,
      "TEAM_LOOKING_FOR_PLAYER": 85,
      "TOURNAMENT_LOOKING_FOR_TEAMS": 32,
      "OPPONENT_WANTED": 28,
      "UMPIRE_AVAILABLE": 12,
      "COACH_AVAILABLE": 7
    },
    "topCities": ["Surat", "Ahmedabad", "Rajkot"],
    "postsThisWeek": 42
  }
}
```

---

### API 102. Feature / Boost a Classifieds Post (Premium)

- **Method**: `POST`
- **Endpoint**: `/classifieds/:postId/boost`
- **Access**: Authenticated (Post Author)
- **Description**: Promotes the classifieds post to the top of the feed for a given duration.
- **Request Payload**:
```json
{
  "durationDays": 7,
  "targetScope": "city"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Post boosted for 7 days",
  "data": {
    "postId": "clf_001",
    "boostedUntil": "2026-11-08",
    "isFeatured": true
  }
}
```

---

### API 103. Get Nearby / Location-Based Classifieds

- **Method**: `GET`
- **Endpoint**: `/classifieds/nearby`
- **Access**: Authenticated
- **Query Params**: `latitude=21.1702&longitude=72.8311&radiusKm=30&type=PLAYER_LOOKING_FOR_TEAM&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "postId": "clf_005",
        "type": "TEAM_LOOKING_FOR_PLAYER",
        "title": "Vesu Warriors need a Wicket Keeper",
        "city": "Surat",
        "distanceKm": 4.2,
        "playerRole": "Wicket Keeper",
        "format": "T20",
        "postedAt": "2026-11-01T09:00:00Z"
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 12, "hasNext": false }
  }
}
```

---

## Module 15: Ground & Venue Directory (7 APIs)

> **Domain Scope**: Searchable directory of cricket grounds, turf arenas, and box cricket venues. Ground owners can list facilities, players and organizers can discover and contact them.  
> **Status**: 🟡 **PLANNED — MEDIUM PRIORITY**

---

### API 104. Register / List a Ground (Ground Owner)

- **Method**: `POST`
- **Endpoint**: `/grounds`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "name": "Victory Turf Cricket Arena",
  "address": "123 Ring Road, Vesu, Surat",
  "city": "Surat",
  "state": "Gujarat",
  "latitude": 21.1580,
  "longitude": 72.8200,
  "pitchTypes": ["Turf", "Matting"],
  "facilities": ["Flood lights", "Changing rooms", "Parking", "Cafeteria"],
  "pitchCount": 2,
  "capacity": 500,
  "contactName": "Ramesh Mehta",
  "contactMobile": "+919988776655",
  "pricePerHour": 2500,
  "availableFormats": ["T20", "T10", "Box Cricket"],
  "photos": []
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Ground listed successfully",
  "data": {
    "groundId": "gnd_001",
    "name": "Victory Turf Cricket Arena",
    "status": "PENDING_REVIEW"
  }
}
```

---

### API 105. Search Grounds & Venues

- **Method**: `GET`
- **Endpoint**: `/grounds`
- **Access**: Authenticated
- **Query Params**: `city=surat&pitchType=Turf|Matting|All&format=T20&facilities=floodlights&page=1&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "groundId": "gnd_001",
        "name": "Victory Turf Cricket Arena",
        "address": "Vesu, Surat",
        "city": "Surat",
        "pitchTypes": ["Turf"],
        "facilities": ["Flood lights", "Changing rooms", "Parking"],
        "pitchCount": 2,
        "pricePerHour": 2500,
        "rating": 4.3,
        "reviewsCount": 18,
        "photos": ["https://cdn.cricauction.app/grounds/gnd_001_1.jpg"],
        "distanceKm": null
      }
    ],
    "pagination": { "page": 1, "limit": 10, "total": 34, "hasNext": true }
  }
}
```

---

### API 106. Get Ground Details

- **Method**: `GET`
- **Endpoint**: `/grounds/:groundId`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "groundId": "gnd_001",
    "name": "Victory Turf Cricket Arena",
    "address": "123 Ring Road, Vesu, Surat",
    "city": "Surat",
    "latitude": 21.1580,
    "longitude": 72.8200,
    "pitchTypes": ["Turf", "Matting"],
    "facilities": ["Flood lights", "Changing rooms", "Parking", "Cafeteria"],
    "pitchCount": 2,
    "capacity": 500,
    "contactName": "Ramesh Mehta",
    "contactMobile": "+919988776655",
    "pricePerHour": 2500,
    "availableFormats": ["T20", "T10", "Box Cricket"],
    "rating": 4.3,
    "reviewsCount": 18,
    "photos": [
      "https://cdn.cricauction.app/grounds/gnd_001_1.jpg",
      "https://cdn.cricauction.app/grounds/gnd_001_2.jpg"
    ]
  }
}
```

---

### API 107. Upload Ground Photos

- **Method**: `POST`
- **Endpoint**: `/grounds/:groundId/photos`
- **Access**: Authenticated (Ground Owner)
- **Headers**: `Content-Type: multipart/form-data`
- **Form Data**: `photos: <binary files[] — max 10>`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "uploadedUrls": [
      "https://cdn.cricauction.app/grounds/gnd_001_3.jpg"
    ]
  }
}
```

---

### API 108. Rate & Review a Ground

- **Method**: `POST`
- **Endpoint**: `/grounds/:groundId/reviews`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "rating": 4,
  "review": "Great turf pitch and floodlights. Parking can be better.",
  "playedAt": "2026-10-28"
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Review submitted",
  "data": {
    "reviewId": "rev_001",
    "rating": 4,
    "newAverageRating": 4.3
  }
}
```

---

### API 109. Get Ground Reviews

- **Method**: `GET`
- **Endpoint**: `/grounds/:groundId/reviews`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "averageRating": 4.3,
    "reviewsCount": 18,
    "items": [
      {
        "reviewId": "rev_001",
        "rating": 4,
        "review": "Great turf pitch and floodlights. Parking can be better.",
        "author": {
          "userId": "usr_112233",
          "name": "Rahul Patel",
          "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg"
        },
        "playedAt": "2026-10-28",
        "createdAt": "2026-10-29T09:00:00Z"
      }
    ],
    "pagination": { "page": 1, "limit": 10, "total": 18, "hasNext": true }
  }
}
```

---

### API 110. Update Ground Details (Ground Owner)

- **Method**: `PATCH`
- **Endpoint**: `/grounds/:groundId`
- **Access**: Authenticated (Ground Owner)
- **Request Payload**: Partial updates to any field from creation.
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Ground details updated"
}
```

---

## Module 16: In-App Direct Messaging — DM (8 APIs + WebSocket)

> **Domain Scope**: Private 1-to-1 messaging between cricketers within the CricAuction platform. No need to share private mobile numbers. Supports text messages, match share cards, and classifieds responses.  
> **Status**: 🟡 **PLANNED — MEDIUM PRIORITY**

---

### API 111. Send a Direct Message

- **Method**: `POST`
- **Endpoint**: `/messages`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "recipientUserId": "usr_112233",
  "text": "Hey Rahul, saw your classifieds post. Would love to have you in our team!",
  "attachmentType": null
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "data": {
    "messageId": "msg_001",
    "conversationId": "conv_001",
    "text": "Hey Rahul, saw your classifieds post. Would love to have you in our team!",
    "sentAt": "2026-11-01T12:00:00Z",
    "status": "DELIVERED"
  }
}
```

---

### API 112. List My Conversations (Inbox)

- **Method**: `GET`
- **Endpoint**: `/messages/conversations`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "conversationId": "conv_001",
        "participant": {
          "userId": "usr_948214",
          "name": "Hardik Patel",
          "photo": "https://cdn.cricauction.app/avatars/usr_948214.jpg"
        },
        "lastMessage": {
          "text": "Hey Rahul, saw your classifieds post. Would love to have you in our team!",
          "sentAt": "2026-11-01T12:00:00Z",
          "isFromMe": false
        },
        "unreadCount": 1
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 8, "hasNext": false }
  }
}
```

---

### API 113. Get Conversation Messages

- **Method**: `GET`
- **Endpoint**: `/messages/conversations/:conversationId`
- **Access**: Authenticated
- **Query Params**: `page=1&limit=30`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "conversationId": "conv_001",
    "participant": {
      "userId": "usr_948214",
      "name": "Hardik Patel",
      "photo": "https://cdn.cricauction.app/avatars/usr_948214.jpg"
    },
    "items": [
      {
        "messageId": "msg_001",
        "text": "Hey Rahul, saw your classifieds post. Would love to have you in our team!",
        "isFromMe": false,
        "sentAt": "2026-11-01T12:00:00Z",
        "status": "READ"
      }
    ],
    "pagination": { "page": 1, "limit": 30, "total": 12, "hasNext": false }
  }
}
```

---

### API 114. Mark Conversation as Read

- **Method**: `PATCH`
- **Endpoint**: `/messages/conversations/:conversationId/read`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": { "unreadCount": 0 }
}
```

---

### API 115. Get Unread Message Count (Badge)

- **Method**: `GET`
- **Endpoint**: `/messages/unread-count`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": { "unreadConversations": 3, "totalUnreadMessages": 7 }
}
```

---

### API 116. Delete a Message (Unsend)

- **Method**: `DELETE`
- **Endpoint**: `/messages/:messageId`
- **Access**: Authenticated (Sender Only, within 5 minutes)
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Message deleted"
}
```

---

### API 117. Block a User (DM Context)

- **Method**: `POST`
- **Endpoint**: `/messages/block`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "targetUserId": "usr_112233"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "User blocked. They can no longer message you."
}
```

---

### API 118. Unblock a User

- **Method**: `DELETE`
- **Endpoint**: `/messages/block/:targetUserId`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "User unblocked"
}
```

---

### Real-Time DM WebSocket Events

**Connected via**: `wss://api.cricauction.app/ws/v1/messages?token=<JWT>`

| Event Name | Direction | Payload Key Fields |
|:---|:---|:---|
| `DM_NEW_MESSAGE` | Server → Client | `conversationId`, `messageId`, `text`, `senderUserId`, `sentAt` |
| `DM_MESSAGE_READ` | Server → Client | `conversationId`, `messageId`, `readAt` |
| `DM_TYPING_INDICATOR` | Server ↔ Client | `conversationId`, `senderUserId`, `isTyping` |
| `DM_MESSAGE_DELETED` | Server → Client | `conversationId`, `messageId` |
| `DM_CONVERSATION_BLOCKED` | Server → Client | `conversationId`, `blockedByUserId` |
| `DM_UNREAD_COUNT_UPDATE` | Server → Client | `unreadConversations`, `totalUnreadMessages` |

---

## Module 17: Cricket Gear Marketplace (10 APIs)

> **Domain Scope**: Buy and sell cricket equipment, gear, accessories, and service listings within the community. Similar to OLX but cricket-specific.  
> **Status**: 🟡 **PLANNED — MEDIUM PRIORITY**

---

### API 119. Create a Marketplace Listing

- **Method**: `POST`
- **Endpoint**: `/marketplace/listings`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "category": "BAT",
  "title": "SS Ton Magnum Cricket Bat — Unused",
  "description": "Grade 2 English Willow bat, bought 3 months ago. Barely used. Includes toe guard and grip.",
  "brand": "SS",
  "condition": "LIKE_NEW",
  "price": 4500,
  "isNegotiable": true,
  "city": "Surat",
  "state": "Gujarat",
  "contactPreference": "IN_APP"
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "message": "Listing published",
  "data": {
    "listingId": "mkt_001",
    "category": "BAT",
    "status": "ACTIVE"
  }
}
```

**Supported `category` values**: `BAT`, `BALL`, `GLOVES`, `PADS`, `HELMET`, `KIT_BAG`, `SHOES`, `JERSEY`, `ACADEMY_COACHING`, `TROPHY_SUPPLIER`, `MERCHANDISE`, `OTHER`

---

### API 120. Upload Listing Photos

- **Method**: `POST`
- **Endpoint**: `/marketplace/listings/:listingId/photos`
- **Access**: Authenticated (Listing Owner)
- **Headers**: `Content-Type: multipart/form-data`
- **Form Data**: `photos: <binary files[] — max 8>`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "uploadedUrls": ["https://cdn.cricauction.app/marketplace/mkt_001_1.jpg"]
  }
}
```

---

### API 121. List Marketplace Items

- **Method**: `GET`
- **Endpoint**: `/marketplace/listings`
- **Access**: Authenticated
- **Query Params**: `category=BAT|BALL|...&city=surat&condition=NEW|LIKE_NEW|GOOD|FAIR&minPrice=1000&maxPrice=10000&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "listingId": "mkt_001",
        "category": "BAT",
        "title": "SS Ton Magnum Cricket Bat — Unused",
        "condition": "LIKE_NEW",
        "price": 4500,
        "isNegotiable": true,
        "city": "Surat",
        "thumbnail": "https://cdn.cricauction.app/marketplace/mkt_001_1.jpg",
        "seller": {
          "userId": "usr_948214",
          "name": "Hardik Patel",
          "photo": "https://cdn.cricauction.app/avatars/usr_948214.jpg"
        },
        "postedAt": "2026-11-01T08:00:00Z"
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 64, "hasNext": true }
  }
}
```

---

### API 122. Get Marketplace Listing Detail

- **Method**: `GET`
- **Endpoint**: `/marketplace/listings/:listingId`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "listingId": "mkt_001",
    "category": "BAT",
    "title": "SS Ton Magnum Cricket Bat — Unused",
    "description": "Grade 2 English Willow bat, bought 3 months ago. Barely used. Includes toe guard and grip.",
    "brand": "SS",
    "condition": "LIKE_NEW",
    "price": 4500,
    "isNegotiable": true,
    "city": "Surat",
    "state": "Gujarat",
    "photos": [
      "https://cdn.cricauction.app/marketplace/mkt_001_1.jpg",
      "https://cdn.cricauction.app/marketplace/mkt_001_2.jpg"
    ],
    "seller": {
      "userId": "usr_948214",
      "name": "Hardik Patel",
      "photo": "https://cdn.cricauction.app/avatars/usr_948214.jpg",
      "city": "Surat",
      "listingsCount": 3
    },
    "viewsCount": 42,
    "status": "ACTIVE",
    "postedAt": "2026-11-01T08:00:00Z"
  }
}
```

---

### API 123. Mark Listing as Sold

- **Method**: `PATCH`
- **Endpoint**: `/marketplace/listings/:listingId/sold`
- **Access**: Authenticated (Listing Owner)
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Listing marked as SOLD",
  "data": { "listingId": "mkt_001", "status": "SOLD" }
}
```

---

### API 124. Delete Marketplace Listing

- **Method**: `DELETE`
- **Endpoint**: `/marketplace/listings/:listingId`
- **Access**: Authenticated (Listing Owner)
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Listing removed"
}
```

---

### API 125. Save / Wishlist a Listing

- **Method**: `POST`
- **Endpoint**: `/marketplace/listings/:listingId/save`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": { "listingId": "mkt_001", "isSaved": true }
}
```

---

### API 126. Get My Saved Marketplace Listings

- **Method**: `GET`
- **Endpoint**: `/marketplace/saved`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "listingId": "mkt_001",
        "title": "SS Ton Magnum Cricket Bat — Unused",
        "price": 4500,
        "condition": "LIKE_NEW",
        "thumbnail": "https://cdn.cricauction.app/marketplace/mkt_001_1.jpg",
        "status": "ACTIVE"
      }
    ]
  }
}
```

---

### API 127. Get My Marketplace Listings

- **Method**: `GET`
- **Endpoint**: `/marketplace/my-listings`
- **Access**: Authenticated
- **Query Params**: `status=ACTIVE|SOLD|EXPIRED&page=1&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "listingId": "mkt_001",
        "title": "SS Ton Magnum Cricket Bat — Unused",
        "price": 4500,
        "status": "ACTIVE",
        "viewsCount": 42,
        "postedAt": "2026-11-01T08:00:00Z"
      }
    ],
    "pagination": { "page": 1, "limit": 10, "total": 3, "hasNext": false }
  }
}
```

---

### API 128. Report a Marketplace Listing

- **Method**: `POST`
- **Endpoint**: `/marketplace/listings/:listingId/report`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "reason": "FAKE_ITEM",
  "description": "The photo looks like it's taken from the internet."
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Report submitted. Our team will review it."
}
```

---

## Module 18: Live Match Streaming (5 APIs)

> **Domain Scope**: Enables organizers and scorers to initiate and manage live match streams directly from the CricAuction app, with viewer counts and stream status.  
> **Status**: 🟢 **PLANNED — LOW PRIORITY**

---

### API 129. Start a Match Stream

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/stream/start`
- **Access**: Organizer (Scorer)
- **Request Payload**:
```json
{
  "streamType": "IN_APP",
  "title": "SPL 2026 — Surat Strikers vs City Warriors | Live!"
}
```
- **Response (201 Created)**:
```json
{
  "success": true,
  "data": {
    "streamId": "str_001",
    "matchId": "match_01",
    "streamKey": "sk_abc123xyz",
    "rtmpUrl": "rtmps://stream.cricauction.app/live/sk_abc123xyz",
    "hls_url": "https://stream.cricauction.app/hls/str_001/index.m3u8",
    "viewerUrl": "https://cricauction.app/watch/str_001",
    "status": "LIVE"
  }
}
```

---

### API 130. Get Live Stream Details

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/stream`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "streamId": "str_001",
    "status": "LIVE",
    "title": "SPL 2026 — Surat Strikers vs City Warriors | Live!",
    "hls_url": "https://stream.cricauction.app/hls/str_001/index.m3u8",
    "viewerCount": 248,
    "startedAt": "2026-10-28T16:00:00Z"
  }
}
```

---

### API 131. End a Match Stream

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/stream/end`
- **Access**: Organizer
- **Response (200 OK)**:
```json
{
  "success": true,
  "message": "Stream ended",
  "data": {
    "streamId": "str_001",
    "status": "ENDED",
    "totalViewers": 312,
    "peakViewers": 248,
    "duration": "2h 15m"
  }
}
```

---

### API 132. List Live & Recent Match Streams

- **Method**: `GET`
- **Endpoint**: `/streams`
- **Access**: Authenticated
- **Query Params**: `status=LIVE|ENDED&city=surat&page=1&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "streamId": "str_001",
        "title": "SPL 2026 — Surat Strikers vs City Warriors",
        "status": "LIVE",
        "viewerCount": 248,
        "thumbnailUrl": "https://cdn.cricauction.app/stream-thumbs/str_001.jpg",
        "matchId": "match_01",
        "startedAt": "2026-10-28T16:00:00Z"
      }
    ],
    "pagination": { "page": 1, "limit": 10, "total": 5, "hasNext": false }
  }
}
```

---

### API 133. Get Stream VOD (Replay)

- **Method**: `GET`
- **Endpoint**: `/streams/:streamId/replay`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "streamId": "str_001",
    "vodUrl": "https://stream.cricauction.app/vod/str_001/index.m3u8",
    "duration": "2h 15m",
    "endedAt": "2026-10-28T18:15:00Z"
  }
}
```

---

## Module 19: AI Highlights & Social Sharing (5 APIs)

> **Domain Scope**: Automatically generated AI highlights from match scoring data — top moments, milestone clips, and shareable graphics for WhatsApp and social media.  
> **Status**: 🟢 **PLANNED — LOW PRIORITY**

---

### API 134. Generate AI Highlight for a Match

- **Method**: `POST`
- **Endpoint**: `/matches/:matchId/highlights/generate`
- **Access**: Organizer
- **Request Payload**:
```json
{
  "types": ["TOP_PERFORMANCES", "SIX_SIXES", "HAT_TRICKS", "MATCH_WINNER"]
}
```
- **Response (202 Accepted)**:
```json
{
  "success": true,
  "message": "Highlight generation queued. Ready in ~2 minutes.",
  "data": {
    "jobId": "hl_job_001",
    "matchId": "match_01",
    "status": "PROCESSING"
  }
}
```

---

### API 135. Get Generated Highlights for a Match

- **Method**: `GET`
- **Endpoint**: `/matches/:matchId/highlights`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "matchId": "match_01",
    "highlights": [
      {
        "highlightId": "hl_001",
        "type": "TOP_PERFORMER",
        "title": "Rahul Patel — 94* off 48 balls",
        "thumbnailUrl": "https://cdn.cricauction.app/highlights/hl_001_thumb.jpg",
        "shareCardUrl": "https://cdn.cricauction.app/highlights/hl_001_card.png",
        "shareLink": "https://cricauction.app/highlights/hl_001",
        "generatedAt": "2026-10-28T19:00:00Z"
      }
    ]
  }
}
```

---

### API 136. Share a Highlight (Generate Share URL)

- **Method**: `POST`
- **Endpoint**: `/highlights/:highlightId/share`
- **Access**: Authenticated
- **Request Payload**:
```json
{
  "platform": "whatsapp"
}
```
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "shareUrl": "https://cricauction.app/highlights/hl_001",
    "shareText": "🏏 Rahul Patel scored 94* off 48 balls for Surat Strikers in SPL 2026! Watch on CricAuction 👇",
    "shareCardUrl": "https://cdn.cricauction.app/highlights/hl_001_card.png"
  }
}
```

---

### API 137. Get My Performance Share Card

- **Method**: `GET`
- **Endpoint**: `/players/:userId/share-card/match/:matchId`
- **Access**: Authenticated
- **Description**: Generates a personalized performance card graphic (like CricHeroes scorecard sharing).
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "shareCardUrl": "https://cdn.cricauction.app/share-cards/usr_112233_match_01.png",
    "deepLink": "https://cricauction.app/match/match_01/performance/usr_112233",
    "expiresAt": "2026-11-07T06:56:14Z"
  }
}
```

---

### API 138. Get Tournament Highlights Reel

- **Method**: `GET`
- **Endpoint**: `/tournaments/:id/highlights`
- **Access**: Authenticated
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "tournamentId": "tourn_spl_2026",
    "tournamentName": "Surat Premier League 2026",
    "highlights": [
      {
        "highlightId": "hl_005",
        "type": "TOURNAMENT_TOP_SCORER",
        "title": "Tournament Top Scorer — Rahul Patel (520 runs)",
        "shareCardUrl": "https://cdn.cricauction.app/highlights/hl_005_card.png"
      }
    ]
  }
}
```

---

## Module 20: Cheer, Reactions & Comments (Already in Module 10)

> Cheer and comment functionality is integrated into the Social Feed (Module 10), APIs 68–71. No additional standalone module needed.

---

## Module 21: Search & Player Discovery (9 APIs)

> **Domain Scope**: Global search for players, teams, tournaments, grounds, and marketplace listings. Location-aware player discovery for finding local cricketers.  
> **Status**: 🔴 **PLANNED — HIGH PRIORITY**

---

### API 139. Global Search

- **Method**: `GET`
- **Endpoint**: `/search`
- **Access**: Authenticated
- **Query Params**: `q=rahul&type=all|players|teams|tournaments|grounds|classifieds|marketplace&page=1&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "query": "rahul",
    "players": [
      {
        "userId": "usr_112233",
        "name": "Rahul Patel",
        "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg",
        "city": "Surat",
        "playingRole": "Batsman",
        "followersCount": 142,
        "isFollowing": false
      }
    ],
    "teams": [],
    "tournaments": [],
    "grounds": [],
    "classifieds": [],
    "marketplace": []
  }
}
```

---

### API 140. Search Players with Filters

- **Method**: `GET`
- **Endpoint**: `/search/players`
- **Access**: Authenticated
- **Query Params**: `q=rahul&city=surat&state=gujarat&playingRole=Batsman|Bowler|All-Rounder|Wicket+Keeper&battingStyle=Right-hand+bat&bowlingStyle=Right-arm+medium&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "userId": "usr_112233",
        "name": "Rahul Patel",
        "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg",
        "city": "Surat",
        "playingRole": "Batsman",
        "battingStyle": "Right-hand bat",
        "tournamentCount": 12,
        "careerRuns": 2480,
        "careerWickets": 28,
        "mvpPoints": 1280,
        "isFollowing": false
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 48, "hasNext": true }
  }
}
```

---

### API 141. Search Tournaments (Discover)

- **Method**: `GET`
- **Endpoint**: `/search/tournaments`
- **Access**: Authenticated
- **Query Params**: `q=surat&city=surat&state=gujarat&format=T20&status=upcoming|ongoing&page=1&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "tournamentId": "tourn_spl_2026",
        "name": "Surat Premier League 2026",
        "location": "Surat, Gujarat",
        "format": "T20",
        "startDate": "2026-09-05",
        "status": "upcoming",
        "registrationOpen": true,
        "teamsCount": 10,
        "playersRegistered": 128,
        "bannerUrl": "https://cdn.cricauction.app/tournaments/spl_2026_banner.jpg"
      }
    ],
    "pagination": { "page": 1, "limit": 10, "total": 18, "hasNext": true }
  }
}
```

---

### API 142. Search Teams

- **Method**: `GET`
- **Endpoint**: `/search/teams`
- **Access**: Authenticated
- **Query Params**: `q=surat&city=surat&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "teamId": "team_surat_strikers",
        "teamName": "Surat Strikers",
        "logo": "https://cdn.cricauction.app/teams/surat_strikers.png",
        "city": "Surat",
        "captainName": "Hardik Patel",
        "tournamentsPlayed": 8,
        "tournamentsWon": 3
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 24, "hasNext": true }
  }
}
```

---

### API 143. Discover Nearby Players (Location-Based)

- **Method**: `GET`
- **Endpoint**: `/discover/players/nearby`
- **Access**: Authenticated
- **Query Params**: `latitude=21.1702&longitude=72.8311&radiusKm=20&playingRole=Batsman&page=1&limit=20`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "userId": "usr_112233",
        "name": "Rahul Patel",
        "photo": "https://cdn.cricauction.app/avatars/usr_112233.jpg",
        "city": "Surat",
        "distanceKm": 3.2,
        "playingRole": "Batsman",
        "mvpPoints": 1280,
        "isFollowing": false
      }
    ],
    "pagination": { "page": 1, "limit": 20, "total": 84, "hasNext": true }
  }
}
```

---

### API 144. Discover Trending Tournaments

- **Method**: `GET`
- **Endpoint**: `/discover/tournaments/trending`
- **Access**: Authenticated
- **Query Params**: `city=surat&limit=5`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "tournamentId": "tourn_spl_2026",
      "name": "Surat Premier League 2026",
      "format": "T20",
      "status": "upcoming",
      "registrationOpen": true,
      "trendScore": 98,
      "recentRegistrations": 42
    }
  ]
}
```

---

### API 145. Discover Suggested Players to Follow

- **Method**: `GET`
- **Endpoint**: `/discover/players/suggested`
- **Access**: Authenticated
- **Query Params**: `limit=10`
- **Description**: Returns players from your city, tournament teammates, and mutuals.
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "userId": "usr_445566",
      "name": "Vivek Joshi",
      "photo": "https://cdn.cricauction.app/avatars/usr_445566.jpg",
      "city": "Surat",
      "playingRole": "Bowler",
      "mutualFollowersCount": 8,
      "reason": "Plays in your city",
      "isFollowing": false
    }
  ]
}
```

---

### API 146. Get Trending Players (City Spotlight)

- **Method**: `GET`
- **Endpoint**: `/discover/players/trending`
- **Access**: Authenticated
- **Query Params**: `city=surat&limit=10`
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": [
    {
      "userId": "usr_334455",
      "name": "Prateek Shah",
      "photo": "https://cdn.cricauction.app/avatars/usr_334455.jpg",
      "city": "Surat",
      "playingRole": "Batsman",
      "recentRuns": 520,
      "trendScore": 98,
      "mvpPoints": 1480
    }
  ]
}
```

---

### API 147. Get Community Stats (Public)

- **Method**: `GET`
- **Endpoint**: `/community/stats`
- **Access**: Public
- **Response (200 OK)**:
```json
{
  "success": true,
  "data": {
    "totalPlayers": 24800,
    "totalTournaments": 1200,
    "totalMatches": 8400,
    "totalTeams": 4800,
    "activeCities": 48,
    "activeStates": 12
  }
}
```

---

## Summary Matrix: New Module API Count

| Module # | Module Name | New APIs | WebSocket Events | Priority |
|:---:|:---|:---:|:---:|:---:|
| **10** | Social Follow & Activity Feed | 10 | — | 🔴 High |
| **11** | Player Career Stats & CricInsights | 8 | — | 🔴 High |
| **12** | Badges & Awards | 6 | — | 🔴 High |
| **13** | Leaderboards (City/State/National) | 5 | — | 🔴 High |
| **14** | Community Classifieds ("Looking For") | 12 | — | 🔴 High |
| **15** | Ground & Venue Directory | 7 | — | 🟡 Medium |
| **16** | In-App Direct Messaging (DM) | 8 | 6 events | 🟡 Medium |
| **17** | Cricket Gear Marketplace | 10 | — | 🟡 Medium |
| **18** | Live Match Streaming | 5 | — | 🟢 Low |
| **19** | AI Highlights & Social Sharing | 5 | — | 🟢 Low |
| **21** | Search & Player Discovery | 9 | — | 🔴 High |
| **Total** | — | **85 APIs** | **6 Events** | — |

> **Grand Total across both specs**: 62 (existing) + 85 (new) = **147 REST APIs + 14 WebSocket Events**

---

## Architectural Dependency Graph — Community Extensions

```mermaid
flowchart TD
    AUTH["Module 1: Auth\n[COMPLETED]"]
    PROFILE["Module 2: Profile\n[PLANNED]"]
    TOURNAMENT["Module 4-9: Core Tournament\n[PLANNED]"]

    AUTH & PROFILE --> SOCIAL["Module 10: Social Follow & Feed"]
    TOURNAMENT --> STATS["Module 11: Career Stats & CricInsights"]
    STATS --> BADGES["Module 12: Badges & Awards"]
    STATS --> LEADERBOARD["Module 13: Leaderboards"]

    AUTH --> CLASSIFIEDS["Module 14: Community Classifieds"]
    AUTH --> GROUNDS["Module 15: Ground Directory"]
    AUTH --> DM["Module 16: Direct Messaging"]
    AUTH --> MARKETPLACE["Module 17: Marketplace"]

    TOURNAMENT --> STREAMING["Module 18: Live Streaming"]
    STREAMING & STATS --> HIGHLIGHTS["Module 19: AI Highlights"]

    SOCIAL & STATS & CLASSIFIEDS --> SEARCH["Module 21: Search & Discovery"]
```

---

## Recommended Implementation Roadmap

```mermaid
flowchart LR
    P1["Phase 1 — Foundation\n(Months 1-2)\n• Module 11: Career Stats\n• Module 12: Badges\n• Module 13: Leaderboards"]
    P2["Phase 2 — Community\n(Months 3-4)\n• Module 10: Social Feed\n• Module 14: Classifieds\n• Module 21: Search"]
    P3["Phase 3 — Engagement\n(Months 5-6)\n• Module 15: Grounds\n• Module 16: DM\n• Module 17: Marketplace"]
    P4["Phase 4 — Media\n(Months 7-8)\n• Module 18: Streaming\n• Module 19: AI Highlights"]

    P1 --> P2 --> P3 --> P4
```

### Rationale

| Phase | Why First? |
|:---|:---|
| **Phase 1 — Stats, Badges, Leaderboards** | These require only match data (already planned in Module 8). No new external dependencies. Highest user retention impact. |
| **Phase 2 — Social & Classifieds** | Depends on Phase 1 stats for rich social profiles. Community classifieds drive organic user acquisition. |
| **Phase 3 — DM, Grounds, Marketplace** | Depends on an established user base from Phase 2 to drive marketplace and messaging activity. |
| **Phase 4 — Streaming & AI Highlights** | Most infrastructure-intensive. Requires CDN, streaming servers, and AI pipelines. Best done after core community is active. |

---

## New Database Entities Required

| Entity | Description | Used By Module |
|:---|:---|:---|
| `user_follows` | Follow relationships (follower_id, following_id) | 10 |
| `activity_feed` | Feed posts with type, actor, content JSON | 10 |
| `feed_cheers` | Cheer reactions on feed posts | 10 |
| `feed_comments` | Comments on feed posts | 10 |
| `player_batting_stats` | Aggregated batting career statistics | 11 |
| `player_bowling_stats` | Aggregated bowling career statistics | 11 |
| `player_fielding_stats` | Aggregated fielding career statistics | 11 |
| `player_mvp_points` | MVP point ledger by match and tournament | 11, 13 |
| `badges` | Badge definition catalog | 12 |
| `user_badges` | Earned badges per user | 12 |
| `badge_showcase` | Up to 3 showcased badges per user | 12 |
| `leaderboard_snapshots` | Cached leaderboard rankings by scope & period | 13 |
| `classifieds_posts` | Community classifieds listings | 14 |
| `classifieds_responses` | Responses to classifieds | 14 |
| `grounds` | Ground/venue listings | 15 |
| `ground_photos` | Photos for grounds | 15 |
| `ground_reviews` | Reviews and ratings for grounds | 15 |
| `conversations` | DM conversation threads | 16 |
| `messages` | Individual DM messages | 16 |
| `user_blocks` | Blocked user pairs for DMs | 16 |
| `marketplace_listings` | Gear marketplace listings | 17 |
| `marketplace_photos` | Listing photos | 17 |
| `marketplace_saves` | Saved/wishlisted listings | 17 |
| `match_streams` | Live stream sessions | 18 |
| `match_highlights` | AI-generated highlight cards | 19 |

