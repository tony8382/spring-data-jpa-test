# Spring Boot JPA Versioned User Interests & Sports API

本專案是一個基於 **Spring Boot**、**Spring Data JPA** 與 **H2 In-Memory Database** 的示範專案，實作了 **多領域（興趣 & 運動）獨立版本歷史保留與高併發控制系統**。

---

## 🌟 核心架構亮點 (Key Architectural Features)

1. **獨立領域版本控管 (Decoupled Category Versioning)**
   - 使用者 (User) 可同時維護「興趣 (Interests)」與「喜愛的運動 (Sports)」。
   - 採用**獨立版本號解耦設計**：`latest_interest_version` 與 `latest_sport_version`。
   - 更新「運動」只會原子遞增運動版本號，絕不影響興趣版本號，達到零鎖競爭與 100% 獨立歷史演變。

2. **複合主鍵設計 (Composite Primary Key)**
   - `user_interests` 資料表主鍵：`(user_id, interest_name, version)`
   - `user_sports` 資料表主鍵：`(user_id, sport_name, version)`

3. **高併發原生原子更新 (High-Concurrency Atomic Increment)**
   - 採用資料庫原生原子 `+1` 策略 (`UPDATE users SET latest_interest_version = latest_interest_version + 1 WHERE id = ?`)。
   - 持鎖時間僅需微秒（$\mu s$）級別，併發吞吐量極高。
   - 詳細的鎖機制與併發效能對比請參閱 📄 [LOCK_COMPARISON.md](LOCK_COMPARISON.md)。

4. **Lombok 程式碼優化**
   - 全面引入 Lombok（`@Getter`, `@Setter`, `@Builder`, `@RequiredArgsConstructor`），精簡樣板程式碼。

---

## 🛠️ 技術堆疊 (Tech Stack)

- **Java**: JDK 1.8
- **Framework**: Spring Boot 2.7.18
- **ORM / Database**: Spring Data JPA / Hibernate, H2 In-Memory Database
- **Build Tool**: Maven with Maven Wrapper (`mvnw.cmd` / `mvnw`)
- **Utilities**: Lombok

---

## 🚀 快速啟動 (Quick Start)

### 1. 啟動應用程式
在專案根目錄開啟終端機，執行以下指令：

```powershell
# Windows
.\mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

服務啟動後預設於 `http://localhost:8080`。

### 2. 開啟 H2 Web Console
- **Console URL**: `http://localhost:8080/h2-console`
- **JDBC URL**: `jdbc:h2:mem:testdb`
- **User Name**: `sa`
- **Password**: (留空)

---

## 🧪 執行測試 (Running Tests)

專案包含多領域單元測試與**多執行緒併發壓測案例**：

```powershell
.\mvnw.cmd test
```

---

## 📡 REST API 說明 (API Endpoints)

### 1. 取得所有使用者列表 (GET)
- **Endpoint**: `GET /api/users`
- **Response Example**:
```json
[
  {
    "id": 1,
    "name": "Alex Chen",
    "email": "alex@example.com",
    "createdAt": "2026-08-19T21:40:00",
    "latestInterestVersion": 2,
    "latestSportVersion": 1,
    "interests": ["Coding", "Reading", "Music"],
    "sports": ["Swimming", "Cycling"]
  }
]
```

### 2. 興趣管理 API (Interests)
- **POST `/api/users/{id}/interests`**: 更新興趣清單（建立新 `latestInterestVersion`）
- **GET `/api/users/{id}/interests`**: 取得現行最新興趣
- **GET `/api/users/{id}/interests/history`**: 取得歷史所有版本興趣演變

### 3. 運動管理 API (Sports)
- **POST `/api/users/{id}/sports`**: 更新運動清單（建立新 `latestSportVersion`）
- **GET `/api/users/{id}/sports`**: 取得現行最新運動
- **GET `/api/users/{id}/sports/history`**: 取得歷史所有版本運動演變

---

## 📄 延伸文件

- 📄 [併發鎖與版本控制架構設計報告 (LOCK_COMPARISON.md)](LOCK_COMPARISON.md)
