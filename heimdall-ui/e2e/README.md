# End-to-end smoke tests

Playwright tests that open every page of the dashboard against a running demo app.

```bash
# from the repository root
./mvnw -B install -DskipTests
java -Dheimdall.enabled=true -Dheimdall.auth.token=e2e-token -Ddemo.load.enabled=true \
     -jar heimdall-demo/target/quarkus-app/quarkus-run.jar &

cd heimdall-ui
npx playwright install chromium   # once
npm run e2e
```

`HEIMDALL_URL` (default `http://localhost:8080/heimdall/`) and `HEIMDALL_TOKEN` (default
`e2e-token`) point the tests elsewhere. A page added to the dashboard gets its own test
in `pages.spec.ts`.
