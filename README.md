# Spring Boot JPA Versioned User Interests, Sports & Meal Orders API

本專案是一個基於 **Spring Boot**、**Spring Data JPA** 與 **H2 In-Memory Database** 的示範專案，實作了三個核心功能：

- **興趣版本保留 (Versioned Interests)**
- **運動版本保留 (Versioned Sports)**
- **訂餐申請單 (Meal Orders)** — 含個人每日自動序號 `ORD_{USERNAME}_{YYYYMMDD}{001}`

---

## 🌟 核心架構亮點 (Key Architectural Features)

### 1. 獨立領域版本控管 (Decoupled Category Versioning)
- 使用者 (User) 可同時維護「興趣 (Interests)」與「運動 (Sports)」。
- 採用**獨立版本號解耦設計**：`latest_interest_version` 與 `latest_sport_version`。
- 更新「運動」只會遞增運動版本號，絕不影響興趣版本號，達到零鎖競爭與 100% 獨立歷史演變。

### 2. 複合主鍵設計 (Composite Primary Key)
- `user_interests` 資料表主鍵：`(user_id, interest_name, version)`
- `user_sports` 資料表主鍵：`(user_id, sport_name, version)`
- `user_daily_order_seq` 資料表主鍵：`(user_id, order_date)`

### 3. 訂餐申請單 & 個人每日序號 (Meal Orders with Per-User Daily Seq)
- 每張訂餐單具有 DB 物理主鍵 `id` (Auto Increment) 與業務單號 `orderNo`（人類可讀）。
- 序號格式：`ORD_{USERNAME}_{YYYYMMDD}{001}` (如 `ORD_ALEXCHEN_20260819003`)
- 個人每日從 `001` 重新計算，不同使用者之間完全獨立。

### 4. Lombok 程式碼優化
- 全面引入 Lombok，精簡樣板程式碼。

---

## ⚙️ 併發設計說明：為什麼 Sport/Interest 和 Meal Order 選了不同的方案？

這是本專案最關鍵的設計決策之一，值得仔細說明。

### Sport / Interest 版本號 → 純原子遞增 (Atomic Increment Only)

```sql
UPDATE users SET latest_interest_version = latest_interest_version + 1 WHERE id = ?
```

**為什麼可以這樣做？**

`users` 資料表在使用者建立時就已存在這一行，**計數器所在的行永遠存在**。
因此每次更新都是單純的 `UPDATE`，資料庫引擎對該行上微秒 X-Lock，完成即釋放。
不需要處理「第一次才需要建立計數器行」的問題。

```
Thread 1: UPDATE users SET latest_interest_version = latest_interest_version + 1 (得 1)
Thread 2: UPDATE users SET latest_interest_version = latest_interest_version + 1 (得 2)
→ 完全原子，無競爭 ✅
```

---

### Meal Order 序號 → 原子遞增 + 悲觀鎖 (Atomic Increment + Pessimistic Lock)

訂餐序號使用獨立的 `user_daily_order_seq(user_id, order_date, seq)` 表來管理。

**為什麼不能只用純原子遞增？**

因為 `user_daily_order_seq` 是**按照 (user_id, order_date) 動態產生的**：
使用者在某一天的第一張訂單，這張序號表中**完全不存在這個 key 的行**。

若多個 Thread 同時下「今天第一單」：

```
Thread 1: UPDATE seq WHERE date='2026-08-20' → 0 rows updated (行不存在)
Thread 2: UPDATE seq WHERE date='2026-08-20' → 0 rows updated (行不存在)
Thread 1: INSERT seq=1 ✅
Thread 2: INSERT seq=1 ❌ Primary Key 衝突！
```

這就是純原子遞增**無法解決**的「不存在行的首次插入競爭 (Insert Race Condition)」問題。

**解法：悲觀鎖保護 Upsert**

在 `createMealOrder` 的最開始，先用悲觀鎖鎖住 User 行：

```sql
SELECT * FROM users WHERE id = ? FOR UPDATE   ← 鎖住 User 行
```

這樣同一個 User 的所有訂單建立請求會自動序列化，不再有多個 Thread 同時嘗試首次插入的問題：

```
Thread 1: LOCK user row → INSERT seq=1 → COMMIT → 釋放鎖
Thread 2: 等待鎖 → UPDATE seq=seq+1 → 得 seq=2 → COMMIT
Thread 3: 等待鎖 → UPDATE seq=seq+1 → 得 seq=3 → COMMIT
→ 全部成功，序號唯一 ✅
```

**第二天以後（seq 行已存在）**，悲觀鎖依然保護首次插入，之後也只需 `UPDATE`。

### 方案對比表

| 特性 | Interest/Sport 版本號 | Meal Order 序號 |
|------|----------------------|----------------|
| 計數器位置 | `users` 資料表（永遠存在） | `user_daily_order_seq`（按日動態建立） |
| 首次行問題 | 無（行已存在） | 有（每天第一單需 INSERT） |
| 併發策略 | 純原子 UPDATE | 悲觀鎖 + 原子 UPDATE |
| DB 鎖持有時間 | 微秒（單純 UPDATE） | 略長（含 INSERT/讀回/ORDER 建立） |
| 適用場景 | 固定 key 的計數器 | 動態 key 的計數器（含 upsert 需求） |

---

## 🛠️ 技術堆疊 (Tech Stack)

- **Java**: JDK 1.8
- **Framework**: Spring Boot 2.7.18
- **ORM / Database**: Spring Data JPA / Hibernate, H2 In-Memory Database
- **Build Tool**: Maven with Maven Wrapper (`mvnw.cmd` / `mvnw`)
- **Utilities**: Lombok

---

## 🚀 快速啟動 (Quick Start)

```powershell
# Windows
.\mvnw.cmd spring-boot:run
```

服務啟動後預設於 `http://localhost:8080`。

**H2 Web Console**: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:testdb`
- User: `sa` / Password: (留空)

---

## 🧪 執行測試 (Running Tests)

```powershell
.\mvnw.cmd test
```

涵蓋興趣版本、運動版本、訂單序號、以及 **多執行緒高併發壓測**（全部 14 項通過）。

---

## 📡 REST API 說明 (API Endpoints)

### 使用者 (Users)
| Method | Endpoint | 說明 |
|--------|----------|------|
| `GET` | `/api/users` | 取得所有使用者 |
| `POST` | `/api/users` | 建立新使用者 |
| `GET` | `/api/users/{id}` | 取得指定使用者 |

### 興趣管理 (Interests)
| Method | Endpoint | 說明 |
|--------|----------|------|
| `POST` | `/api/users/{id}/interests` | 更新興趣清單（建立新版本） |
| `GET` | `/api/users/{id}/interests` | 取得最新興趣 |
| `GET` | `/api/users/{id}/interests/history` | 取得所有歷史版本 |

### 運動管理 (Sports)
| Method | Endpoint | 說明 |
|--------|----------|------|
| `POST` | `/api/users/{id}/sports` | 更新運動清單（建立新版本） |
| `GET` | `/api/users/{id}/sports` | 取得最新運動 |
| `GET` | `/api/users/{id}/sports/history` | 取得所有歷史版本 |

### 訂餐申請單 (Meal Orders)
| Method | Endpoint | 說明 |
|--------|----------|------|
| `POST` | `/api/users/{id}/orders` | 建立訂餐單（自動產生單號） |
| `GET` | `/api/users/{id}/orders` | 取得使用者所有訂單 |
| `GET` | `/api/orders/{orderNo}` | 依業務單號查詢訂單 |

**建立訂餐單範例 Request Body**：
```json
{
  "itemName": "雞腿便當",
  "amount": 120,
  "orderDate": "2026-08-19"
}
```

**Response 範例**：
```json
{
  "id": 1,
  "orderNo": "ORD_ALEXCHEN_20260819001",
  "userId": 1,
  "userNameSnapshot": "Alex Chen",
  "itemName": "雞腿便當",
  "amount": 120,
  "orderDate": "2026-08-19",
  "dailySeq": 1,
  "createdAt": "2026-08-19T22:00:00"
}
```

---

## 📄 延伸文件

- 📄 [併發鎖與版本控制架構設計報告 (LOCK_COMPARISON.md)](LOCK_COMPARISON.md)
