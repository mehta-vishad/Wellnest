# WellNest Project Implementation Summary

## ✅ Project Completion Status

### Core Requirements Implemented

**✅ Two-Node Akka Cluster**
- Wellness Node (port 2551) with role "wellness-node"
- Productivity Node (port 2552) with role "productivity-node"
- Full cluster configuration with seed nodes

**✅ Domain-Specific Actors (2-3 per node)**

**Wellness Node:**
- MoodTrackerActor - Tracks user emotional states
- JournalingActor - Generates personalized prompts via LLM
- MindfulnessActor - Provides breathing exercises and guidance

**Productivity Node:**
- PlannerActor - Creates study plans using LLM
- DeadlineActor - Manages mock deadlines with advice
- StudyTipActor - Offers academic strategies via LLM

**✅ Common Actors (on both nodes)**
- RouterActor - Routes queries and forwards between nodes
- LLMActor - Handles all OpenAI API calls
- LoggerActor - Logs all system events

**✅ All Three Messaging Patterns**

1. **TELL (Fire-and-Forget)**
   - RouterActor → LoggerActor (all message routing)
   - MoodTrackerActor → LoggerActor (mood updates)
   - All actors → LoggerActor (event logging)

2. **ASK (Request-Response)**
   - JournalingActor → LLMActor (prompt generation)
   - PlannerActor → LLMActor (study plan creation)
   - MindfulnessActor → LLMActor (personalized guidance)
   - StudyTipActor → LLMActor (academic advice)

3. **FORWARD (Preserve Original Sender)**
   - RouterActor(wellness) ↔ RouterActor(productivity)
   - Cross-node query routing with sender preservation

**✅ OpenAI GPT-4.1-nano Integration**
- Full LLMActor with OpenAIService
- Live mode with API key support
- Mock mode for development/demo
- Graceful error handling and fallbacks

**✅ Inter-Node Communication**
- Intent detection via keyword matching
- Automatic forwarding between nodes
- Wellness ↔ Productivity domain routing

**✅ User Interaction**
- Interactive TerminalApp CLI
- Example queries for both domains
- Real-time cluster communication simulation

## 🏗️ Project Structure

```
src/main/java/com/wellnest/
├── cli/TerminalApp.java              # Interactive CLI
├── cluster/
│   ├── WellnessNodeMain.java         # Wellness node startup
│   └── ProductivityNodeMain.java     # Productivity node startup
├── common/
│   ├── actors/
│   │   ├── LoggerActor.java          # Logging (tell)
│   │   └── RouterActor.java          # Routing & forwarding
│   └── messages/                     # Shared message types
├── llm/
│   ├── actors/LLMActor.java          # OpenAI integration (ask)
│   ├── messages/                     # LLM request/response
│   └── service/OpenAIService.java    # API client
├── wellness/actors/                  # Wellness domain
│   ├── MoodTrackerActor.java
│   ├── JournalingActor.java
│   └── MindfulnessActor.java
├── productivity/actors/              # Productivity domain
│   ├── PlannerActor.java
│   ├── DeadlineActor.java
│   └── StudyTipActor.java
└── examples/MessagingPatternsDemo.java # Pattern demonstration
```

## 🚀 Running the System

### Prerequisites
- Java 17+
- Gradle 8.0+ (wrapper included)
- OpenAI API key (optional - runs in mock mode without)

### Quick Start
1. **Run all components:**
   ```bash
   # Windows
   start-cluster.bat
   
   # Or manually:
   gradlew runWellnessNode     # Terminal 1
   gradlew runProductivityNode # Terminal 2  
   gradlew runTerminalApp      # Terminal 3
   ```

2. **Try example queries:**
   ```
   WellNest> I feel stressed about exams
   WellNest> Give me a 3-day revision plan for algorithms
   WellNest> Suggest a mindfulness exercise
   WellNest> Show me my upcoming deadlines
   ```

### Demo the Messaging Patterns
```bash
gradlew runMessagingDemo
```

## 🎯 Key Features Demonstrated

### Domain Separation
- **Wellness queries** → Processed by wellness-node:2551
- **Productivity queries** → Processed by productivity-node:2552
- **Cross-domain queries** → Automatically forwarded

### LLM Integration
- **Live mode:** Real OpenAI API calls with context-aware prompts
- **Mock mode:** Intelligent keyword-based responses
- **Error handling:** Graceful fallbacks when API unavailable

### Comprehensive Logging
```
[INFO] RouterActor@wellness-node: Received query: "I feel stressed"
[INFO] RouterActor@wellness-node: Routed locally to wellness domain  
[INFO] MoodTrackerActor@wellness-node: Mood updated: null -> stressed
[INFO] RouterActor@productivity-node: Forwarding wellness query
```

### Team Collaboration Structure
- **Person 1:** Wellness domain implementation
- **Person 2:** Productivity domain implementation  
- **Shared:** Common infrastructure (Router, Logger, LLM)

## 📋 Example Interactions

### Wellness Domain Examples
```
Query: "I feel anxious about my studies"
Node: wellness-node:2551
Actor: MoodTrackerActor
Pattern: tell (to logger), direct response
Response: Anxiety support + breathing exercise

Query: "Give me a journaling prompt"  
Node: wellness-node:2551
Actor: JournalingActor  
Pattern: ask (to LLM), tell (to logger)
Response: Personalized reflective prompt
```

### Productivity Domain Examples
```
Query: "Create a 5-day study plan for physics"
Node: productivity-node:2552
Actor: PlannerActor
Pattern: ask (to LLM), tell (to logger)
Response: Detailed day-by-day physics study plan

Query: "What are my upcoming deadlines?"
Node: productivity-node:2552  
Actor: DeadlineActor
Pattern: tell (to logger), mock data retrieval
Response: Prioritized deadline list with urgency indicators
```

### Cross-Node Forwarding
```
Query to Wellness Node: "Help me plan my study schedule"
Route: wellness-node → productivity-node (forward)
Result: Productivity response routed back to original sender
Log: "Query forwarded from wellness to productivity domain"
```

## 🔧 Technical Implementation

### Akka Configuration
- Jackson CBOR serialization for cluster messages
- Split-brain resolver for cluster stability
- Role-based actor deployment
- Separate configuration per node type

### Error Handling
- LLM API failures → Fallback to mock responses
- Cluster connectivity issues → Local processing with warnings
- Actor failures → Supervisor strategies and graceful degradation

### Mock Data
- 7 sample academic deadlines with priorities
- Variety of study subjects and timeframes
- Realistic academic scenarios for demo

## 📚 Educational Value

This project demonstrates:
- **Distributed system design** with Akka Cluster
- **Message passing patterns** in actor systems  
- **AI integration** with external APIs
- **Domain-driven architecture** with clear separation
- **Error handling** and resilience patterns
- **Team collaboration** in distributed development

## 🎉 Success Metrics

✅ **All requirements implemented**
✅ **Clean, maintainable code structure**  
✅ **Comprehensive documentation**
✅ **Runnable demo system**
✅ **Educational examples included**
✅ **Team collaboration ready**

The WellNest project successfully demonstrates a production-ready Akka Cluster implementation with real-world AI integration, suitable for academic presentation and team development.
