# StaySync CI/CD Pipeline Mimarisi

StaySync deposu için [ci-cd.yml](.github/workflows/ci-cd.yml) dosyası, **katmanlı kalite kapısı (quality gate)** yaklaşımıyla tasarlanmıştır. Herhangi bir aşama başarısız olursa sonraki adımlara geçilmez ve `deploy` işi tetiklenmez.

## Pipeline Akışı

```text
1. Checkout & Setup (Java 21, Maven Cache, Chrome/WebDriver)
   │
   ▼
2. Build & Unit Test        ──► mvn -B test -DexcludedGroups=integration,e2e,ai-agent
   │
   ▼
3. Integration Test         ──► mvn -B test -Dgroups=integration (H2 In-Memory DB)
   │
   ▼
4. E2E Test                 ──► mvn -B test -Dgroups=e2e (Headless Chrome Selenium)
   │
   ▼
5. AI Agent Test            ──► mvn -B test -Dgroups=ai-agent (JSON + Markdown Rapor)
   │
   ▼ (yalnızca tüm adımlar PASS ise)
6. Deploy                   ──► mvn -B package -DskipTests & Release JAR
```

## Aşamaların Sorumlulukları

1. **Code Checkout & Setup**: Kaynak kodu çeker, Temurin JDK 21 ve Maven önbelleğini hazırlar, E2E testleri için Headless Chrome kurulumunu yapar.
2. **Build & Unit Test**: Dış bağımlılık (DB, tarayıcı, ağ) gerektirmeyen tüm JUnit 5 + Mockito birim testlerini (`integration`, `e2e`, `ai-agent` etiketleri hariç) koşar.
3. **Integration Test**: `application-test.yml` profili ve H2 in-memory veritabanı üzerinde `@SpringBootTest` + `MockMvc` entegrasyon testlerini çalıştırır.
4. **E2E Test**: Uygulamayı rastgele portta ayağa kaldırıp 10 sayfanın Selenium WebDriver senaryolarını Headless Chrome ile doğrular. Hata durumunda `target/screenshots/` altına otomatik ekran görüntüsü kaydeder.
5. **AI Agent Test**: Test ve log çıktıları üzerinden risk, edge-case, validasyon tutarlılığı ve release uygunluk analizi yapar; `GEMINI_API_KEY` veya `OLLAMA_BASE_URL` tanımlı değilse deterministik fallback ile `target/ai-agent-reports/` altına `.json` ve `.md` raporları üretir.
6. **Deploy**: Yalnızca `quality-gate` işi tamamen başarılı olduğunda çalışır; çalıştırılabilir JAR paketini üretir ve yayınlar.

## Üretilen GitHub Actions Artifact'ları

`if: always()` koşulu sayesinde testler başarısız olsa bile aşağıdaki çıktılar yüklenir:
- `target/surefire-reports/`: JUnit XML ve metin test raporları
- `target/ai-agent-reports/`: AI Agent JSON ve Markdown analiz raporları
- `target/screenshots/`: Başarısız Selenium E2E testlerinin ekran görüntüleri
