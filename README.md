# NLP Annotation Platform

**Intelligent collaborative annotation platform for supervised NLP learning**  
ENSAH — Deuxième Année Ingénierie des données — 2025/2026

---

## Stack

| Layer      | Technology          |
|------------|---------------------|
| Backend    | Spring Boot 3.2     |
| Frontend   | Thymeleaf           |
| Security   | Spring Security 6   |
| Database   | MariaDB / MySQL     |
| ML Scripts | Python 3.x          |

---

## Quick Start

### 1. Database

```sql
CREATE DATABASE nlp_annotation_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'nlp_user'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON nlp_annotation_db.* TO 'nlp_user'@'localhost';
FLUSH PRIVILEGES;
```

Edit `src/main/resources/application.properties`:
```properties
spring.datasource.username=nlp_user
spring.datasource.password=your_password
```

### 2. Python (optional – for model training)

```bash
cd python
pip install -r requirements.txt    # no external deps needed for default scripts
```

To use real ML, install:
```bash
pip install scikit-learn pandas numpy
```

### 3. Build & Run

```bash
mvn clean package -DskipTests
java -jar target/nlp-annotation-platform-1.0.0.jar
```

Or with Maven:
```bash
mvn spring-boot:run
```

Open: **http://localhost:8080**

### 4. Default Credentials

| Role      | Username         | Password   |
|-----------|------------------|------------|
| Admin     | `admin`          | `admin123` |
| Annotator | `demo_annotator` | `demo123`  |

---

## Features

### Admin
- **User management** — Create / edit / delete annotators
- **Dataset management** — Create datasets with custom task types & categories
- **Data import** — CSV or JSON upload (columns: `id`, `text1`, optionally `text2`)
- **Auto-assignment** — Randomly distribute N samples to M annotators
- **Agreement metrics** — Fleiss' Kappa computed in real-time
- **Spam detection** — Entropy + speed heuristics to flag random annotators
- **Export** — Download annotations as CSV or JSON
- **Model training** — Launch `train.py` / `test.py` from the UI; view logs & metrics

### Annotator
- **Annotation interface** — Clean one-click labeling with keyboard shortcuts (1, 2, 3…)
- **Navigation** — Previous / Skip / Next through assigned texts
- **Pair tasks** — Side-by-side display for similarity / NLI tasks
- **Personal stats** — Progress, completion rate, avg speed, label distribution

---

## Data Format

### CSV import
```csv
id,text1,text2
1,"This movie was great",
2,"The sky is blue","Water is wet"
```

### JSON import
```json
[
  {"id": "1", "text1": "This movie was great"},
  {"id": "2", "text1": "The sky is blue", "text2": "Water is wet"}
]
```

---

## Task Types & Default Categories

| Task         | Default Labels                        |
|--------------|---------------------------------------|
| Similarity   | similar, not similar                  |
| NLI          | entails, contradiction, neutral       |
| Sentiment    | positive, negative                    |
| Custom       | class_1, class_2 (fully configurable) |

---

## Fleiss' Kappa Interpretation

| κ value   | Interpretation             |
|-----------|----------------------------|
| < 0       | Poor (worse than chance)   |
| 0.00–0.20 | Slight                     |
| 0.21–0.40 | Fair                       |
| 0.41–0.60 | Moderate                   |
| 0.61–0.80 | Substantial                |
| 0.81–1.00 | Almost perfect             |

---

## Spam Detection Algorithm

Annotators are scored on two signals:
1. **Entropy** (60% weight) — Uniform label distribution → high entropy → suspicious
2. **Speed** (40% weight) — Fraction of annotations completed in ≤ 3 seconds

Spam score > 0.7 → automatically flagged. Admin can clear the flag.

---

## Project Structure

```
src/main/java/com/ensah/nlp/
├── entity/          # JPA entities
│   ├── User.java
│   ├── Dataset.java
│   ├── Category.java
│   ├── TextSample.java
│   ├── Assignment.java
│   ├── Annotation.java
│   └── TrainingHistory.java
├── repository/      # Spring Data repositories
├── service/         # Business logic
│   ├── UserService.java
│   ├── DatasetService.java
│   ├── AnnotationService.java
│   ├── AgreementMetricsService.java
│   └── TrainingService.java
├── controller/      # Web MVC controllers
│   ├── AuthController.java
│   ├── AdminController.java
│   └── AnnotatorController.java
└── config/          # Security & initializer

src/main/resources/
├── templates/
│   ├── login.html
│   ├── admin/
│   │   ├── dashboard.html
│   │   ├── users.html
│   │   ├── user-form.html
│   │   ├── datasets.html
│   │   ├── dataset-form.html
│   │   └── dataset-detail.html
│   └── annotator/
│       ├── dashboard.html
│       ├── annotate.html
│       └── stats.html
└── static/
    ├── css/style.css
    └── js/app.js

python/
├── train.py
└── test.py
```

---

## Deliverables

- [x] **Class Diagram** — `docs/class-diagram.puml`
- [x] **Source Code** — Full Spring Boot application
- [x] **Python Scripts** — `python/train.py` & `python/test.py`
- [ ] **Demo Video** — Record with screen capture tool

---

 
