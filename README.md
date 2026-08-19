# Spring Boot JPA Versioned User Interests API

本專案是一個基於 **Spring Boot**、**Spring Data JPA** 與 **H2 In-Memory Database** 的示範專案，實作了 **使用者興趣版本歷史保留與高併發版本控制系統**。

---

## 🌟 核心架構亮點 (Key Architectural Features)

1. **使用者興趣版本號保留 (Versioned Interests Retention)**
   - 使用者 (User) 可擁有多個興趣。
   - 每次更新興趣清單時，系統不會覆蓋舊資料，而是自動在資料庫內建立新版本的興趣紀錄清單。
   - 預設查詢時自動串接 `version` 最大（最新）的一組現行興趣，並提供完整歷史歷程 API。

2. **複合主鍵設計 (Composite Primary Key)**
   - `user_interests` 資料表採用複合主鍵：`(user_id, interest_name, version)`。
   - 兼具資料規範化 (Normalization) 與高覆蓋保護。

3. **高併發原生原子更新 (High-Concurrency Atomic Increment)**
   - 採用資料庫原生原子 `+1` 策略 (`UPDATE users SET latest_version = latest_version + 1 WHERE id = ?`)。
   - 徹底消除高併發下的版本碰撞 (Version Collision) 與資料混淆問題。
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

專案已內建 Maven Wrapper，無需事先安裝 Maven。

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

可直接透過瀏覽器查看記憶體資料庫的資料表與內容：

- **Console URL**: `http://localhost:8080/h2-console`
- **JDBC URL**: `jdbc:h2:mem:testdb`
- **User Name**: `sa`
- **Password**: (留空)

---

## 🧪 執行測試 (Running Tests)

專案包含單元測試與**多執行緒併發壓測案例** (`testConcurrentUpdateUserInterests`)：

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
    "currentVersion": 2,
    "interests": ["Coding", "Reading", "Music"]
  }
]
```

### 2. 取得單一使用者 (GET)

- **Endpoint**: `GET /api/users/{id}`
- 回傳包含最新版本 (`currentVersion`) 及其對應興趣清單的 User 資訊。

### 3. 更新/新增使用者興趣 (POST)

- **Endpoint**: `POST /api/users/{id}/interests`
- **Request Body**:

```json
{
  "interests": ["Coding", "Reading", "AI", "Gaming"]
}
```

- **說明**: 系統會自動執行原子 `latestVersion + 1`，並將這組興趣寫入為最新版本。

### 4. 查詢指定使用者最新興趣 (GET)

- **Endpoint**: `GET /api/users/{id}/interests`
- **Response**: `["Coding", "Reading", "AI", "Gaming"]`

### 5. 查詢指定使用者歷史所有版本興趣 (GET)

- **Endpoint**: `GET /api/users/{id}/interests/history`
- **Response Example**:

```json
[
  {
    "version": 2,
    "createdAt": "2026-08-19T21:40:00",
    "interests": ["Coding", "Reading", "Music"]
  },
  {
    "version": 1,
    "createdAt": "2026-08-19T21:35:00",
    "interests": ["Basketball", "Coding"]
  }
]
```

---

## 📄 延伸文件

- 📄 [併發鎖與版本控制架構設計報告 (LOCK_COMPARISON.md)](LOCK_COMPARISON.md)
