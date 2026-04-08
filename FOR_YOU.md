# FOR_YOU.md — URL Shortener: Học từ Code Review Session này

> *"Viết code chạy được thì dễ. Viết code đúng thì khó hơn. Hiểu tại sao đúng thì mới là level tiếp theo."*

Ngồi lại đây, mình sẽ kể lại toàn bộ buổi hôm nay theo cách mà mình ước gì có người giải thích cho mình hồi năm 3. Không có textbook, không có jargon thừa — chỉ là sự thật trần trụi.

---

## Step 1: Mình bắt đầu từ đâu và tại sao?

### Điểm xuất phát: Đọc toàn bộ trước khi chạm vào bất kỳ dòng code nào

Trước khi gõ một ký tự nào, mình đọc **tất cả** file hiện có. Theo thứ tự này:

```
pom.xml → application.properties → Entity → Repository → Service Interface → ServiceImpl → Controller → Exception Handler
```

Tại sao theo thứ tự đó? Vì đó là **dependency graph** của ứng dụng — từ cái ít phụ thuộc nhất đến cái phụ thuộc nhiều nhất. Đây là mental model quan trọng nhất của Layered Architecture:

```
Controller
    ↓ (dùng)
Service Interface → ServiceImpl
    ↓ (dùng)
Repository
    ↓ (dùng)
Entity
```

Nếu bạn bắt đầu từ Controller và đọc xuống, bạn sẽ gặp những thứ chưa được định nghĩa. Bắt đầu từ dưới lên thì mọi thứ rõ ràng hơn vì bạn đã biết "nguyên liệu" trước khi đọc "công thức".

### Câu hỏi đầu tiên mình đặt ra

> *"Code này chạy được không? Và nếu chạy được, nó có chạy đúng không?"*

Hai câu hỏi này **hoàn toàn khác nhau**. Code compiles ≠ code correct. Và đây là nơi mình tìm thấy 5 bugs.

---

## Step 2: Những hướng khác mình đã nghĩ đến nhưng bỏ qua

### Hướng 1 bị loại: "Thêm Redis Cache luôn đi"

Trong đề bài gốc có đề cập Redis. Mình đã nghĩ đến việc implement Redis cache-aside pattern luôn trong buổi này. Nhưng mình bỏ qua.

**Tại sao?** Vì code hiện tại còn bug cơ bản — có một NullPointerException đang chờ nổ ra. Thêm Redis vào code bị bug giống như bạn trang trí một ngôi nhà đang nghiêng. Trông đẹp hơn nhưng vẫn sẽ sập. **Nguyên tắc: Fix foundation trước, optimize sau.**

### Hướng 2 bị loại: "Viết lại toàn bộ từ đầu"

Một số code reviewer khi thấy code có vấn đề sẽ nói "viết lại đi, nhanh hơn". Mình không làm vậy.

**Tại sao?** Vì bạn đã có kiến trúc đúng — Layered Architecture với Interface/Impl là chuẩn. Chỉ có implementation sai, không phải architecture sai. Viết lại toàn bộ là **overkill** và bạn sẽ mất đi công việc đúng đắn bạn đã làm. Đây là nguyên tắc "Surgical Editing" — chỉ cắt những chỗ cần cắt, không phá cả con bệnh nhân đi mổ lại từ đầu.

### Hướng 3 bị loại: "Giữ nguyên RuntimeException, thêm comment"

Cách dễ nhất là giữ nguyên `throw new RuntimeException("Link không tồn tại")` và chỉ thêm comment giải thích. Mình bác bỏ ngay.

**Tại sao?** Vì comment không enforce behavior. Code sẽ vẫn trả về HTTP 400 cho cả "link không tồn tại" lẫn "link hết hạn". Frontend của bạn (hoặc của người dùng API) sẽ không phân biệt được hai trường hợp này. Trong REST API design, mỗi HTTP status code là một **giao kèo ngữ nghĩa**, không phải tùy ý.

---

## Step 3: Các phần kết nối với nhau như thế nào?

Hãy nghĩ về dự án như một nhà hàng:

```
Customer (HTTP Request)
    ↓
Waiter (Controller) — nhận order, không tự làm món
    ↓
Chef (Service) — nấu theo công thức, không quan tâm kệ đặt ở đâu
    ↓
Pantry Staff (Repository) — lấy nguyên liệu từ kho, không biết công thức
    ↓
Warehouse (Database) — lưu trữ thuần túy
```

Và exception handling là **quầy khiếu nại** — nằm riêng, can thiệp khi có sự cố ở bất kỳ tầng nào.

### Thứ tự thay đổi mình thực hiện và lý do

```
1. Tạo UrlNotFoundException + UrlExpiredException
   ↓ cần thiết để tầng Service dùng
2. Tạo UrlResponse DTO
   ↓ cần thiết để Service trả về đúng kiểu
3. Fix GlobalExceptionHandler (map exceptions → HTTP status đúng)
   ↓ không phụ thuộc gì khác, fix độc lập
4. Cập nhật Interface UrlEntityService (contract thay đổi)
   ↓ cần xong trước khi fix Impl
5. Rewrite UrlEntityServiceImpl (fix tất cả bugs)
   ↓ cần Interface + Exceptions + DTO đã xong
6. Fix Controller (inject Interface, thêm @Valid)
   ↓ cần Service Interface đã đúng
7. Fix Repository (thêm findByLongUrl)
   ↓ cần thiết để Impl gọi được
8. Fix pom.xml (dependency sai)
   ↓ cần thiết để toàn bộ compile
```

Đây là **dependency order** — bạn luôn phải fix "nguyên liệu" trước "công thức". Nếu làm ngược lại, bạn sẽ gặp compile errors chồng chất và mất phương hướng.

---

## Step 4: Tools, methods, frameworks và lý do chọn

### `@ControllerAdvice` / `@RestControllerAdvice`

**Lý do chọn:** Thay vì mỗi Controller tự try-catch, bạn có một nơi duy nhất xử lý exception. Nguyên tắc DRY (Don't Repeat Yourself) ở cấp độ error handling.

**Nếu không dùng:** Mỗi endpoint phải có try-catch riêng. 10 endpoints = 10 chỗ xử lý lỗi, 10 chỗ có thể quên. Một ngày đẹp trời có người thêm endpoint mới và quên try-catch → production sẽ nổ với 500 Internal Server Error thay vì 404.

### Interface + Impl Pattern

**Lý do chọn:** Cho phép thay implementation mà không sửa Controller. Hôm nay bạn dùng MySQL. Ngày mai interview hỏi "thêm Redis cache vào đâu?". Bạn tạo `CachedUrlEntityServiceImpl implements UrlEntityService`, không sửa một dòng nào của Controller. Đây là **Open/Closed Principle** trong thực tế.

**Nếu không dùng (inject thẳng Impl):** Controller biết bạn đang dùng implementation cụ thể. Muốn swap? Phải sửa Controller. Ở scale nhỏ thì ổn, nhưng ở scale dự án thật thì đây là technical debt đắt tiền.

### `@Transactional`

**Lý do chọn:** Trong `createNewShortUrl`, bạn gọi `repository.save()` hai lần — lần 1 để lấy ID, lần 2 để lưu shortCode. Nếu lần 2 fail, bạn sẽ có một row trong DB không có `shortUrl`. `@Transactional` đảm bảo: cả hai thành công, hoặc cả hai rollback.

**Analogy:** Giống như chuyển tiền ngân hàng — trừ tài khoản A và cộng tài khoản B phải là một atomic operation. Không thể trừ xong rồi fail ở bước cộng.

### `Optional<T>` + `.map().orElseGet()`

Đây là functional style thay vì imperative style. Thay vì:

```java
// Imperative (if-else)
UrlEntity existing = repo.findByLongUrl(longUrl);
if (existing != null) {
    return toResponse(existing, baseUrl);
} else {
    return createNewShortUrl(longUrl, expiredAt);
}
```

Ta viết:

```java
// Functional (Optional chaining)
return repo.findByLongUrl(longUrl)
    .map(existing -> toResponse(existing, baseUrl))
    .orElseGet(() -> createNewShortUrl(longUrl, expiredAt));
```

Hai đoạn code làm **y hệt nhau**. Nhưng đoạn dưới không thể bị quên null check, vì `Optional` bắt buộc bạn xử lý cả hai trường hợp.

---

## Step 5: Những tradeoff mình đã thực hiện

### Tradeoff 1: Idempotency vs. Flexible URL Management

Mình thêm `findByLongUrl` để nếu bạn POST cùng một URL hai lần, hệ thống trả về short code cũ thay vì tạo mới.

**Cái gì được:** Không có duplicate data, tiết kiệm DB space, behavior nhất quán.

**Cái gì mất:** User không thể tạo 2 short codes khác nhau cho cùng 1 URL (e.g., tracking links cho 2 campaigns khác nhau). Đây là tính năng hợp lệ mà Bitly thật sự có. Mình chọn đơn giản trước, vì đây là MVP intern project — không phải Bitly production.

### Tradeoff 2: Hardcode `http://localhost:8080/` vs. Config

Trong `toResponse()`, mình hardcode base URL.

**Cái gì được:** Simple, không cần config thêm.

**Cái gì mất:** Khi deploy lên server thật, bạn phải tìm và sửa trong code. Đúng hơn phải đưa vào `application.properties`:

```properties
app.base-url=http://localhost:8080
```

Và inject bằng `@Value("${app.base-url}")`. Đây là improvement tiếp theo bạn nên làm.

### Tradeoff 3: Simplicity vs. Scalability trong click tracking

Mình để click tracking trong `@Transactional` method. Đơn giản, đúng. Nhưng ở scale 1 triệu click/giây, đây là row-level lock liên tục. Senior sẽ đề xuất async batching hoặc Redis INCR. Đây là tradeoff có ý thức: đơn giản trước, scale sau.

---

## Step 6: Những sai lầm và dead end chúng ta gặp

### Dead end 1: Import Lombok bị mất khi sửa Controller

Khi mình thêm `import jakarta.validation.Valid`, mình vô tình xóa mất `import lombok.RequiredArgsConstructor`. IDE báo lỗi compile.

**Bài học:** Khi bạn thay thế một block code, đừng chỉ nhìn vào nội dung — nhìn vào **tất cả imports** mà block đó cung cấp. Đây là lý do luôn cần đọc lại file sau khi chỉnh sửa.

### Dead end 2: `createNewShortUrl` bị cảnh báo "unused"

IDE cảnh báo method đó không được dùng, nhưng thực ra nó được gọi bởi lambda. Đây là false positive từ static analysis.

**Bài học:** IDE warnings là bạn nhưng không phải chân lý tuyệt đối. Warning "unused" với lambda references thường là false positive. Biết phân biệt warning nào cần fix và warning nào có thể ignore có lý do.

### Dead end 3: `spring-boot-starter-data-jpa-test` không tồn tại

Dependency gốc trong `pom.xml` reference đến một artifact không có trên Maven Central. Build sẽ fail dù code Java hoàn toàn đúng.

**Bài học:** `pom.xml` là nền móng. Copy-paste dependencies từ Stack Overflow rất nguy hiểm. Luôn verify trên [mvnrepository.com](https://mvnrepository.com) trước khi commit.

---

## Step 7: Những cạm bẫy cần tránh trong tương lai

### Cạm bẫy 1: "Null là giá trị hợp lệ" — phải document rõ ràng

Trong code của bạn, `expiredAt = null` có nghĩa "URL không có hạn". Nhưng code cũ không biết điều này → NPE im lặng chờ nổ.

**Rule:** Mỗi lần bạn thấy một field có thể null, hãy tự hỏi: *"Null ở đây có nghĩa là gì? Ai phụ thuộc vào field này? Họ có biết nó có thể null không?"*

### Cạm bẫy 2: Double save() mà không có @Transactional

Pattern hai lần save là một race condition tiềm ẩn nếu không có transaction. Nếu server crash giữa hai lần save, bạn có orphan data. Nhớ: bất cứ lúc nào bạn viết `repository.save()` hai lần trong một method, hãy đặt `@Transactional`.

### Cạm bẫy 3: Inject concrete class thay vì interface trong Spring

Spring không warning bạn khi bạn inject `UrlEntityServiceImpl` thay vì `UrlEntityService`. Code vẫn chạy. Nhưng bạn đã khóa chặt Controller với Implementation cụ thể. Một năm sau, bạn muốn thêm caching bằng Spring AOP Proxy → không thể, vì AOP hoạt động qua interface.

**Rule:** Trong Spring, inject **luôn là interface**. Implementation chỉ xuất hiện trong chính class đó tự annotate `@Service`.

### Cạm bẫy 4: HTTP status codes không phải decoration

Nhiều intern nghĩ HTTP status chỉ là con số cho đẹp. Không phải. Chúng là **giao kèo** với client:

- `404 Not Found` = "thứ này chưa bao giờ tồn tại ở đây"
- `410 Gone` = "thứ này từng tồn tại nhưng đã biến mất vĩnh viễn"
- `400 Bad Request` = "request của mày sai format/logic"
- `500 Internal Server Error` = "lỗi ở phía server, không phải mày"

Dùng sai status code khiến client-side caching (CDN, browser) hoạt động sai. Nếu bạn trả `400` cho "link expired" — client sẽ không retry vì nghĩ request của họ sai.

---

## Step 8: Điều một Senior sẽ nhận ra mà Beginner bỏ qua

### Senior nhìn vào thứ tự `@ExceptionHandler`

`RuntimeException` là superclass của `UrlNotFoundException` và `UrlExpiredException`. Spring chọn handler cụ thể nhất trước — nhưng đây là behavior implementation-specific. Luôn đặt specific handlers trước, generic fallback sau. Đừng dựa vào thứ tự ngầm định.

### Senior hỏi về collision trong Base62

`Base62Converter.encode(entity.getId())` — short code phụ thuộc vào auto-increment ID. Điều này có vấn đề tiềm ẩn:

1. **Predictable:** người dùng có thể đoán shortCode → enumerate tất cả URLs.
2. **Sequential:** `a`, `b`, `c`... quá dễ đoán next URL.

Senior sẽ hỏi: "Tại sao không dùng UUID truncated hoặc hash?" và câu trả lời đúng là: "MVP thì đủ. Khi cần security, switch sang hashing strategy bằng cách thêm một `impl` mới — không sửa gì cả nhờ Interface pattern."

### Senior thấy thiếu index trên `long_url` column

Bạn có `findByLongUrl(longUrl)` trong Repository. MySQL sẽ full-table scan mỗi lần check idempotency trừ khi có index. Với 1 triệu rows, query này sẽ rất chậm.

Fix trong Entity:

```java
@Table(name = "urls", indexes = {
    @Index(name = "idx_long_url", columnList = "longUrl")
})
```

Senior biết rằng JPA là abstraction — bên dưới vẫn là SQL, và SQL performance vẫn phụ thuộc vào index.

### Senior lo ngại về click tracking bottleneck

Mỗi lần redirect, bạn `save()` entity để tăng `clickCount`. Điều này có nghĩa 1000 người cùng click → 1000 concurrent writes vào cùng một row → row-level lock → bottleneck. Senior sẽ đề xuất: move click tracking vào Redis (`INCR` command) hoặc async batching. Không phải vì code bạn "sai", mà vì ở scale thật, đây là điểm nghẽn đầu tiên.

---

## Step 9: Bài học áp dụng được cho mọi dự án khác

### Bài học 1: "Make it work, make it right, make it fast" — theo thứ tự đó

Kent Beck nói điều này từ những năm 1990 và nó vẫn đúng. Hôm nay chúng ta làm "make it right" — fix bugs, đúng architecture, đúng HTTP semantics. Chúng ta không vội "make it fast" (Redis cache) vì "make it right" chưa xong.

Áp dụng ở đâu: bất kỳ dự án nào. Đừng optimize code chưa correct. Đừng add features vào code chưa stable.

### Bài học 2: Dependency Graph là bản đồ của bạn

Trước bất kỳ task nào — debug, refactor, thêm feature — hãy vẽ (dù trong đầu) dependency graph. Câu hỏi quan trọng: *"Cái này phụ thuộc vào cái gì? Cái gì phụ thuộc vào cái này?"*

Thay đổi interface → phải update tất cả implementations và callers. Thêm field vào entity → phải update DTO + mapping + test. Bản đồ dependency ngăn bạn bị bất ngờ.

### Bài học 3: Code là giao tiếp — với người khác và với tương lai của bạn

`throw new RuntimeException("Link không tồn tại")` — ai đó sẽ catch `Exception` ở đâu đó và log ra, rồi không biết làm gì tiếp.

`throw new UrlNotFoundException(shortCode)` — exception handler biết trả 404, monitoring biết đây là business error, bạn của 6 tháng sau đọc code biết ngay context.

**Naming matters. Type safety matters. Code đọc được nhiều lần hơn được viết.**

### Bài học 4: Interface là hợp đồng — không sửa tùy tiện

Khi bạn thay đổi interface, tất cả implementations phải update. Đây là breaking change. Trong team thật, bạn phải deprecated method cũ rồi migrate dần. Hôm nay chúng ta làm một lần vì chỉ có một impl. Nhưng khi team grow, nguyên tắc này cực kỳ quan trọng.

### Bài học 5: Validation là "bouncers", normalization là "doctors"

`@NotBlank` trên `UrlRequest` là bouncers ở cửa — từ chối request sai format trước khi vào trong. `normalizeUrl()` trong Service là doctor — sửa chữa những input hợp lệ nhưng không hoàn hảo (thiếu `https://`).

**Nguyên tắc:** Validation reject. Normalization tolerate và sửa. Đừng lộn xộn hai việc này.

---

## Tóm lại, bạn đã học gì hôm nay?

| Concept | Trước | Sau buổi này |
|---------|-------|--------------|
| Layered Architecture | Biết cấu trúc | Biết tại sao và thứ tự thay đổi |
| Interface/Impl | Biết viết | Biết DI phải inject interface, không phải impl |
| Exception Handling | Biết try-catch | Biết HTTP semantics + @ControllerAdvice pattern |
| Null safety | Biết null = bad | Biết document null intent + Optional chaining |
| @Transactional | Chưa rõ | Biết khi nào cần (2 saves = cần transaction) |
| pom.xml | Biết add dependency | Biết verify artifact tồn tại trước khi commit |

---

## Bước tiếp theo để đi xa hơn

Theo thứ tự ưu tiên:

1. **Chạy thử với Postman** — POST `localhost:8080/api/v1/shorten` với `{"longUrl": "google.com"}`. Xem response có đúng `UrlResponse` không.
2. **Thêm `@Index` vào UrlEntity** — production-readiness.
3. **Đưa `base-url` vào `application.properties`** — không hardcode.
4. **Viết test cho `normalizeUrl()` và idempotency** — đây là điểm "khoe" với interviewer.
5. **Thêm Redis cache** — sau khi test pass, implement cache-aside pattern.

---

> *"Bạn không học bằng cách xem người khác code. Bạn học bằng cách hiểu tại sao họ quyết định như vậy, rồi áp dụng reasoning đó khi tự làm."*

**Good luck, và nhớ đọc lại file này trước mỗi buổi phỏng vấn.**
