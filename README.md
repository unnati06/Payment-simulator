# Payment Processing Simulator (Java)

A small, self-contained Java project that simulates a card payment authorization
gateway, built to practice and demonstrate hands-on **test automation, unit /
functional / integration testing, and CI/CD** skills — not a production
payment system, and not connected to any real card network or bank.

## What it does

1. Accepts a `TransactionRequest` (card, amount, currency, merchant, STAN).
2. Validates the card using the **Luhn checksum algorithm** (ISO/IEC 7812-1),
   expiry, and CVV format.
3. Validates the amount and currency against configurable limits.
4. Encodes the request as a simplified **ISO 8583**-style fixed-width message
   (the standard messaging format used across real card payment networks),
   with fields for PAN, processing code, amount, STAN, and currency.
5. Decodes the wire message back and returns an `APPROVED` / `DECLINED_*`
   result with a generated authorization code.

This models the shape of a real authorization pipeline (validate → encode →
transmit → decode → decide) in a way that's fully unit-testable without any
external dependencies, network calls, or real card data.

## Project structure

```
src/main/java/com/paymentsim/
  model/        Card, TransactionRequest, TransactionResult, TransactionStatus
  iso8583/      ISO8583Message, ISO8583Parser, ISO8583ParseException
  validation/   CardValidator (Luhn), AmountValidator
  service/      PaymentProcessor, PaymentGatewayException

src/test/java/com/paymentsim/
  validation/   CardValidatorTest, AmountValidatorTest        (unit tests)
  iso8583/      ISO8583ParserTest                              (unit tests)
  service/      PaymentProcessorTest                           (unit tests)
  integration/  PaymentFlowIntegrationTest                     (integration tests)
```

## Testing approach

- **Unit tests** isolate each component (Luhn validation, amount/currency
  rules, ISO 8583 encode/decode) using JUnit 5, including parameterized tests
  (`@ParameterizedTest`, `@ValueSource`, `@CsvSource`) for boundary and
  edge-case coverage.
- **Functional tests** cover each decline reason exposed by `PaymentProcessor`
  (invalid card, expired card, invalid amount, unsupported currency, duplicate
  STAN) as distinct, independently-verifiable behaviors.
- **Integration tests** (`PaymentFlowIntegrationTest`) exercise the validation
  layer, the ISO 8583 message layer, and the service layer together in a
  single authorization flow and a mixed batch of transactions, the way they'd
  run together in production.
- Expiry-dependent tests inject a fixed reference month so results are
  deterministic regardless of when the suite runs.

## Running the tests

```bash
mvn test          # run unit + functional + integration tests
mvn verify         # also enforces the JaCoCo coverage threshold (80% instructions)
```

After running, an HTML coverage report is generated at:

```
target/site/jacoco/index.html
```

## CI/CD

`.github/workflows/ci.yml` runs the full test suite and the JaCoCo coverage
check on every push and pull request to `main`, and uploads the coverage
report as a build artifact — a minimal but real CI/CD pipeline around the
test suite.

## Notes / scope

- The ISO 8583 implementation here models the standard's core structure
  (MTI + data elements) for learning and testing purposes; it is **not** a
  certified or complete implementation of the ISO 8583 wire protocol (no
  bitmaps, no TLV encoding, no full field set).
- All card numbers used in tests are well-known publicly documented test PANs
  (e.g. `4111111111111111`), not real card data.
