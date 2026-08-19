# 併發鎖與版本控制架構設計報告 (Concurrency & Locking Architecture Report)

本文件詳細分析在 **Spring Boot + Spring Data JPA** 架構下，本專案三個核心功能所採用的高併發控制策略，以及為什麼不同情境選擇了不同的解法。

---

## 1. 業務情境與難點分析 (Business Context)

本專案具備三個需要版本號或序號管理的功能：

| 功能                 | 版本/序號 Key               | 計數器位置                      | 是否可能首次建立？        |
| -------------------- | --------------------------- | ------------------------------- | ------------------------- |
| 興趣版本 (Interests) | 固定：`userId`              | `users.latest_interest_version` | ❌（User 建立時已初始化） |
| 運動版本 (Sports)    | 固定：`userId`              | `users.latest_sport_version`    | ❌（User 建立時已初始化） |
| 訂餐序號 (Orders)    | 動態：`(userId, orderDate)` | `user_daily_order_seq`          | ✅（每天第一單才會建立）  |

這個**「計數器行是否永遠存在」**的差異，是選用不同方案的核心原因。

---

## 2. 高併發挑戰 (Concurrency Challenges)

### 情境 A：固定 Key 的計數器（Interests / Sports）

當同一個 `userId` 同時收到多個平行更新請求：

- **主鍵碰撞 (Constraint Collision)**：若未保護，多個請求可能同時計算出相同 `version`，導致 `DataIntegrityViolationException`。
- **版本號混淆 (Data Corruption)**：不同請求的興趣/運動項目被錯誤混在同一 `version` 中。

### 情境 B：動態 Key 的計數器（Orders）

當同一個 `userId` 在同一天同時送出多張訂單：

- 除了情境 A 的問題外，還多了**首次插入競爭 (Insert Race Condition)**：
  當天的第一張訂單，`user_daily_order_seq` 中**不存在這個 `(userId, date)` 行**。
  兩個 Thread 同時執行 `UPDATE` 都拿到 0 rows，然後都嘗試 `INSERT seq=1`，
  其中一個必定 Primary Key 衝突失敗。

---

## 3. 方案比較表 (Strategy Comparison)

| 評比項目          | 純原子更新 (Atomic Increment)   | 悲觀鎖 + 原子更新 (Pessimistic Lock + Atomic)    | 顯式悲觀鎖 (Pessimistic Lock Only)     | 樂觀鎖 (Optimistic Lock) |
| :---------------- | :------------------------------ | :----------------------------------------------- | :------------------------------------- | :----------------------- |
| **運作機制**      | `UPDATE SET col = col + 1`      | `SELECT FOR UPDATE` + `UPDATE SET col = col + 1` | `SELECT FOR UPDATE` + `SELECT MAX()`   | `@Version` + 失敗重試    |
| **適用 Key 類型** | 固定（行永遠存在）              | 動態（行可能不存在，需 upsert）                  | 兩者皆可                               | 兩者皆可（需重試邏輯）   |
| **持鎖時間**      | ⭐ 極短（微秒，僅 UPDATE 瞬間） | 略長（涵蓋 upsert + 訂單建立）                   | 長（涵蓋 SELECT MAX + 所有 Java 邏輯） | 無鎖                     |
| **死鎖風險**      | ⭐ 幾乎為 0                     | 低（鎖同一行）                                   | 較高（多表交叉鎖定）                   | 0                        |
| **失敗處理**      | 自動回滾，後續請求正確接手      | 序列化執行，全數成功                             | 排隊等待                               | 需 Client 端重試         |
| **本專案採用**    | ✅ Interest / Sport 版本號      | ✅ Meal Order 序號                               | —                                      | —                        |

---

## 4. 本專案實作解析

### 4.1 Interest / Sport 版本號：純原子遞增 ⭐

**實作位置**：[`UserRepository.java`](file:///e:/code/spring-jpa-test/src/main/java/com/example/demo/repository/UserRepository.java)

```java
@Modifying(clearAutomatically = true)
@Query("UPDATE User u SET u.latestInterestVersion = u.latestInterestVersion + 1 WHERE u.id = :userId")
int incrementInterestVersion(@Param("userId") Long userId);

@Modifying(clearAutomatically = true)
@Query("UPDATE User u SET u.latestSportVersion = u.latestSportVersion + 1 WHERE u.id = :userId")
int incrementSportVersion(@Param("userId") Long userId);
```

**為什麼可以只用純原子遞增？**

`users` 資料表的行在使用者建立時就已存在，計數器行永遠不需要「首次建立」。
因此每次操作都是單純的 `UPDATE`，資料庫在執行這條 SQL 的**微秒內**施加行鎖，完成即釋放：

```
Thread 1: UPDATE users SET latest_interest_version = latest_interest_version + 1  (得 v1)
Thread 2: UPDATE users SET latest_interest_version = latest_interest_version + 1  (排隊微秒後得 v2)
→ 100% 原子，無競爭 ✅
```

**`clearAutomatically = true` 的作用**：SQL 執行完畢後，Spring Data JPA 自動清空一級快取 (Persistence Context)，確保後續 `findById` 讀到 DB 最新遞增後的版本號，而非快取中的舊值。

---

### 4.2 Meal Order 訂餐序號：悲觀鎖 + 原子遞增

**實作位置**：[`UserRepository.java`](file:///e:/code/spring-jpa-test/src/main/java/com/example/demo/repository/UserRepository.java)（悲觀鎖）& [`UserDailyOrderSeqRepository.java`](file:///e:/code/spring-jpa-test/src/main/java/com/example/demo/repository/UserDailyOrderSeqRepository.java)（原子遞增）

```java
// Step 1: 悲觀鎖鎖住 User 行，同 userId 的請求強制序列化
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT u FROM User u WHERE u.id = :id")
Optional<User> findByIdWithLock(@Param("id") Long id);

// Step 2: 原子遞增 (userId, orderDate) 的序號
@Modifying(clearAutomatically = true)
@Query("UPDATE UserDailyOrderSeq s SET s.seq = s.seq + 1 WHERE s.userId = :userId AND s.orderDate = :orderDate")
int incrementSeq(@Param("userId") Long userId, @Param("orderDate") LocalDate orderDate);
```

**為什麼需要悲觀鎖？**

`user_daily_order_seq(userId, orderDate)` 是按天動態產生的行。  
每天第一張訂單時，這行**不存在**，需要 `INSERT seq=1`（Upsert）。  
若不加鎖，多個 Thread 同時嘗試 INSERT 相同 PK 會衝突：

```
❌ 無鎖情境（Thread 1 & 2 同時下今天第一單）：
  Thread 1: incrementSeq → 0 rows (行不存在)
  Thread 2: incrementSeq → 0 rows (行不存在)
  Thread 1: INSERT seq=1  ✅
  Thread 2: INSERT seq=1  ❌ Primary Key 衝突！

✅ 加上悲觀鎖後：
  Thread 1: SELECT FOR UPDATE (鎖住 user 行)
  Thread 2: SELECT FOR UPDATE (排隊等待)
  Thread 1: incrementSeq → 0 rows → INSERT seq=1 → COMMIT → 釋放鎖
  Thread 2: 取得鎖 → incrementSeq → UPDATE 得 seq=2 → COMMIT
  Thread 3: 取得鎖 → incrementSeq → UPDATE 得 seq=3 → COMMIT
  → 全部成功 ✅
```

---

## 5. 事務回滾與序號完整性 (Rollback & Zero Gap)

在 Spring 的 `@Transactional` 保護下：

1. `UPDATE latest_interest_version = latest_interest_version + 1` 執行後，數值在 Transaction 內暫存。
2. 若後續步驟（如寫入 `user_interests`）發生任何 Exception，Spring 觸發 `ROLLBACK`。
3. 資料庫 Undo Log 將計數器**強制回復成原始數值**。
4. 下一個請求到達時讀到的仍是正確值，進而精準 `+1`，**不留下任何跳號或版本空洞**。

訂餐序號同理：若 `createMealOrder` 中途失敗，`user_daily_order_seq.seq` 亦會被 Undo Log 回復。

---

## 6. 多執行緒併發驗證 (Multi-threaded Verification)

本專案包含以下併發壓測案例（全部通過 ✅）：

| 測試案例                                                                                                             | 執行緒數 | 驗證項目                                             |
| -------------------------------------------------------------------------------------------------------------------- | -------- | ---------------------------------------------------- |
| [`UserInterestTests.testConcurrentUpdateUserInterests`](src/test/java/com/example/demo/UserInterestTests.java)       | 10       | 10 個版本各自唯一，最終 `latestInterestVersion = 10` |
| [`MealOrderTests.testConcurrentOrderCreationForSameUserSameDay`](src/test/java/com/example/demo/MealOrderTests.java) | 5        | 5 張訂單各自唯一序號，全數成功無 PK 衝突             |

```
[INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```
