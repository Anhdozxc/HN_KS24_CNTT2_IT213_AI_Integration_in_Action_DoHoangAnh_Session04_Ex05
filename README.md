# Bài 5 - Workflow sự cố khẩn cấp (Console Alert)

Project độc lập sử dụng Java 17, Spring Boot, Spring Data JPA, H2, SLF4J và Gradle.

## 1. Luồng xử lý

```text
+-----------------------+
| Tin nhắn thô tài xế   |
| ORDER=...; PLATE=...  |
+-----------+-----------+
            |
            v
+-----------------------+
| IncidentETLService    |
| parse + validate      |
+-----------+-----------+
            |
            v
+----------------------------------+
| SAVE DB - PHASE 1               |
| Transaction REQUIRES_NEW         |
| HIGH/CRITICAL -> PENDING         |
| LOW/MEDIUM    -> NOT_REQUIRED    |
| COMMIT độc lập                    |
+----------------+-----------------+
                 |
                 v
        +-------------------+
        | HIGH / CRITICAL ? |
        +----+----------+---+
             | NO       | YES
             |          v
             |  +-----------------------+
             |  | ConsoleAlertService   |
             |  | SLF4J RED ALERT       |
             |  +-----+-------------+---+
             |        |             |
             |     thành công     exception
             |        |             |
             |        v             v
             |  +----------+  +-----------------+
             |  | SUCCESS  |  | catch + log lỗi |
             |  +-----+----+  +--------+--------+
             |        |                |
             |        +-------+--------+
             |                |
             |                v
             |  +--------------------------------+
             |  | UPDATE STATUS - PHASE 2        |
             |  | Transaction REQUIRES_NEW       |
             |  | SUCCESS hoặc FAILED + error    |
             |  | COMMIT độc lập                 |
             |  +---------------+----------------+
             |                  |
             +------------------+
                                v
                       +----------------+
                       | Kết thúc        |
                       +----------------+
```

## 2. Thiết kế chịu lỗi

Workflow cố ý không bọc toàn bộ quy trình trong cùng một transaction:

1. **Pha 1 - lưu sự cố:** `savePhaseOne()` chạy với `REQUIRES_NEW` và `saveAndFlush()`. Bản ghi được commit trước khi gọi thiết bị cảnh báo. HIGH/CRITICAL có trạng thái ban đầu `PENDING`; LOW/MEDIUM là `NOT_REQUIRED`.
2. **Cô lập ngoại lệ:** lời gọi `ConsoleAlertService` nằm trong `try-catch`. Mọi lỗi phát cảnh báo được ghi bằng SLF4J, không ném ngược về transaction pha 1.
3. **Pha 2 - cập nhật kết quả:** `markSuccessPhaseTwo()` hoặc `markFailedPhaseTwo()` mở một transaction `REQUIRES_NEW` khác. Khi thất bại, DB lưu thêm nội dung lỗi trong `notificationError` để tra cứu.
4. **Phòng vệ lớp hai:** lỗi hiếm gặp khi cập nhật trạng thái FAILED cũng được catch và log riêng. Bản ghi pha 1 vẫn tồn tại ở trạng thái PENDING, giúp kỹ thuật viên tìm và đối soát.
5. `@Version` cung cấp optimistic locking, tránh hai tiến trình đồng thời ghi đè trạng thái của cùng một sự cố.

`IncidentPersistenceService` được tách thành Spring bean riêng để lời gọi `@Transactional` đi qua proxy. Nếu đặt các phương thức transaction trong chính `IncidentETLService` rồi tự gọi nội bộ, Spring AOP sẽ không áp dụng transaction như mong muốn.

## 3. Định dạng tin nhắn đầu vào

```text
ORDER=ORD-1001; PLATE=29A-123.45; URGENCY=HIGH; DESCRIPTION=Xe hong lop; TIME=2026-08-17T09:15:00
```

- Các trường bắt buộc: `ORDER`, `PLATE`, `URGENCY`, `DESCRIPTION`, `TIME`.
- `URGENCY`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`.
- `TIME`: ISO Local Date Time, ví dụ `2026-08-17T09:15:00`.
- Để giả lập thiết bị cảnh báo lỗi, thêm `SIMULATE_ALERT_FAILURE` vào `DESCRIPTION`.

## 4. Chạy project

Windows:

```powershell
.\gradlew.bat clean test
.\gradlew.bat bootRun
```

Linux/macOS:

```bash
./gradlew clean test
./gradlew bootRun
```

Ứng dụng demo tự chạy hai bản tin: một cảnh báo thành công và một cảnh báo giả lập thất bại. Database H2 được lưu tại thư mục `data/`.

## 5. Kết quả mong đợi

```text
PHASE 1 COMMITTED - incidentId=1, orderCode=ORD-1001, notificationStatus=PENDING
|                 RED ALERT - LOGISTICS INCIDENT              |
PHASE 2 COMMITTED - incidentId=1, notificationStatus=SUCCESS

PHASE 1 COMMITTED - incidentId=2, orderCode=ORD-1002, notificationStatus=PENDING
ALERT DELIVERY FAILED - incidentId=2; phase 1 data remains committed
PHASE 2 COMMITTED - incidentId=2, notificationStatus=FAILED

================ DATABASE RESULT ================
id=1 | order=ORD-1001 | urgency=HIGH | notificationStatus=SUCCESS
id=2 | order=ORD-1002 | urgency=CRITICAL | notificationStatus=FAILED
=================================================
```

Đây chính là minh chứng rằng lỗi cảnh báo không rollback dữ liệu sự cố đã lưu ở pha 1.

Log được lấy từ lần chạy thật nằm tại `docs/console-run-evidence.log`.
