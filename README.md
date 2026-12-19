# Spring Batch：SFTP 檔案自動匯入資料庫

企業系統之間很常用「丟檔案」交換資料：上游系統每天把 CSV 放到 SFTP，下游系統再把資料匯入自己的資料庫。這個專案用 **Spring Batch** 實作這段流程：讀取 SFTP 上的所有 CSV → 轉換資料 → 寫入 MySQL。

適合的情境：取代每天手動下載、整理 Excel、再登打進系統的人工作業。

## 流程

```
SFTP /upload/*.csv
      │  ① MultiResourceItemReader：一次讀取資料夾裡的所有 CSV
      ▼
ItemProcessor
      │  ② 資料轉換（範例：姓名轉大寫）
      ▼
RepositoryItemWriter
      │  ③ 透過 Spring Data JPA 寫入 MySQL，每 10 筆提交一次（chunk）
      ▼
MySQL person 資料表
```

Spring Batch 會把每次執行的狀態記錄在資料庫裡（JobRepository），執行失敗時可以查到是哪一批、哪一筆出錯。

## 專案結構

| 檔案 | 說明 |
| --- | --- |
| `config/BatchConfig.java` | 定義 Job、Step，以及 Reader／Processor／Writer |
| `config/SftpConfig.java` | 建立 SFTP 連線 |
| `util/SftpUtil.java` | 從 SFTP 讀取檔案並轉成 Spring 的 Resource |
| `controller/JobController.java` | 用 API 手動觸發匯入 |
| `listener/MyJobCompletionListener.java` | Job 完成或失敗時的處理（可以接通知） |

## 執行

需要 JDK 17、Maven、Docker。

```bash
# 1. 啟動 MySQL、phpMyAdmin、SFTP
docker compose up -d

# 2. 放一個 CSV 到 SFTP 的上傳資料夾（就是專案下的 ./sftp）
mkdir -p sftp && cp src/main/resources/data.csv sftp/

# 3. 啟動應用程式（啟動時會連線 SFTP，所以要先完成步驟 1）
./mvnw spring-boot:run

# 4. 觸發匯入
curl http://localhost:8080/jobs/import
```

到 http://localhost:8989（phpMyAdmin）查看 `spring-batch` 資料庫的 `person` 資料表，就能看到匯入的資料。

CSV 格式：

```csv
name,email
Aweit,aweit@example.com
```

> `docker-compose.yml` 與 `application.yaml` 裡的帳密都是本機開發用的預設值，正式環境請改用環境變數或密碼管理工具。

## 可以再擴充的方向

- 用 `@Scheduled` 或 Quartz 每天定時執行，不必手動觸發
- 匯入完成後把檔案搬到 `/done`，失敗的搬到 `/error`，並寄信通知
- 加上資料驗證，格式錯誤的資料寫到錯誤報表，不中斷整批匯入

## 技術

Spring Boot 3.1、Spring Batch 5、Spring Data JPA、MySQL、JSch（SFTP）、Docker Compose

## 作者

朱偉誌（阿偉）｜資深 Java 全端工程師，專做製造業與零售業的企業系統：ERP 報表、PLM 整合、流程自動化。

- GitHub：[@aweit-zhu](https://github.com/aweit-zhu)
- 技術部落格：https://aweit-zhu.github.io
