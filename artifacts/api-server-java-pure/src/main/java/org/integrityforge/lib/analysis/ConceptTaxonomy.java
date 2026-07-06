package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.regex.Pattern;

public class ConceptTaxonomy {

    public static class ConceptDefinition {
        public String canonical;
        public String category;
        public List<String> aliases;

        public ConceptDefinition(String canonical, String category, String... aliases) {
            this.canonical = canonical;
            this.category = category;
            this.aliases = Arrays.asList(aliases);
        }
    }

    public static final List<ConceptDefinition> CONCEPT_TAXONOMY = Arrays.asList(
        new ConceptDefinition("Large Language Models (LLMs)", "technology", "large language models", "large language model", "llms", "llm"),
        new ConceptDefinition("Retrieval-Augmented Generation (RAG)", "technology", "retrieval-augmented generation", "retrieval augmented generation", "rag", "rag systems", "rag system"),
        new ConceptDefinition("Reinforcement Learning from Human Feedback (RLHF)", "method", "reinforcement learning from human feedback", "rlhf", "human feedback reinforcement"),
        new ConceptDefinition("GPT-3", "technology", "gpt-3", "gpt3", "gpt 3"),
        new ConceptDefinition("GPT-4", "technology", "gpt-4", "gpt4", "gpt 4"),
        new ConceptDefinition("Llama 2", "technology", "llama 2", "llama2", "llama-2"),
        new ConceptDefinition("BERT", "technology", "bert", "bidirectional encoder representations"),
        new ConceptDefinition("Transformer", "technology", "transformer", "transformers", "transformer architecture"),
        new ConceptDefinition("Fine-tuning", "method", "fine-tuning", "finetuning", "fine tuning", "supervised fine-tuning", "sft"),
        new ConceptDefinition("Foundation Models", "technology", "foundation models", "foundation model"),
        new ConceptDefinition("Question Answering", "task", "question answering", "qa tasks", "qa task", "question-answering"),
        new ConceptDefinition("Text Summarization", "task", "text summarization", "summarization", "summarizing"),
        new ConceptDefinition("Machine Translation", "task", "machine translation", "translation task"),
        new ConceptDefinition("Sentiment Analysis", "task", "sentiment analysis", "sentiment classification"),
        new ConceptDefinition("Hallucination", "problem", "hallucination", "hallucinations", "hallucinate", "model hallucination"),
        new ConceptDefinition("Human Alignment", "problem", "human alignment", "alignment", "aligning models", "model alignment"),
        new ConceptDefinition("Factual Consistency", "problem", "factual consistency", "factuality", "factual errors"),
        new ConceptDefinition("Bias", "problem", "bias", "biases", "gender bias", "social bias"),
        new ConceptDefinition("Explainable AI", "technology", "explainability", "explainable ai", "xai", "interpretability", "transparency", "transparent models"),
        new ConceptDefinition("Safety", "problem", "safety", "safety guardrails", "harmful outputs"),
        new ConceptDefinition("Transfer Learning", "method", "transfer learning"),
        new ConceptDefinition("Instruction Tuning", "method", "instruction tuning", "instruction-tuned"),
        new ConceptDefinition("Prompt Engineering", "method", "prompt engineering", "in-context learning", "few-shot prompting"),
        new ConceptDefinition("Multimodal Learning", "method", "multimodal learning", "multimodal", "cross-modal"),
        new ConceptDefinition("Clinical Decision Support", "task", "clinical decision support", "clinician trust", "clinical adoption", "physician trust", "physician confidence"),
        new ConceptDefinition("Medical Diagnosis", "task", "medical diagnosis", "clinical diagnosis", "healthcare diagnosis"),
        new ConceptDefinition("Healthcare AI", "technology", "healthcare ai", "medical ai", "clinical ai"),
        new ConceptDefinition("Medical Imaging", "task", "medical imaging", "clinical imaging", "chest x-ray", "mri", "ct scan", "image segmentation"),
        new ConceptDefinition("Federated Learning", "method", "federated learning", "collaborative learning", "decentralized learning"),
        new ConceptDefinition("Privacy Preservation", "problem", "privacy preservation", "privacy-preserving", "patient privacy", "data confidentiality", "privacy"),
        new ConceptDefinition("Deep Learning", "method", "deep learning", "neural network", "neural networks", "cnn", "convolutional neural network", "transformer", "transformers", "vision transformer", "vit"),
        new ConceptDefinition("Clinical Validation", "task", "clinical validation", "clinical studies", "clinical trial", "hospital deployment"),
        new ConceptDefinition("Support Vector Machine", "method", "support vector machine", "svm"),
        new ConceptDefinition("Random Forest", "method", "random forest", "rf")
    );

    public static final Set<String> GENERIC_ACADEMIC_TERMS = new HashSet<>(Arrays.asList(
        "language", "paper", "study", "result", "system", "model", "models", "research",
        "analysis", "training", "method", "performance", "approach", "results", "systems",
        "methods", "approaches", "framework", "frameworks", "process", "processes",
        "evaluation", "evaluations", "technique", "techniques", "study", "studies", "data"
    ));

    public static List<String> extractScientificConceptsFromText(String text) {
        Set<String> matched = new LinkedHashSet<>();
        String lower = text.toLowerCase();

        for (ConceptDefinition def : CONCEPT_TAXONOMY) {
            for (String alias : def.aliases) {
                String escaped = Pattern.quote(alias);
                Pattern pattern = Pattern.compile("\\b" + escaped + "\\b", Pattern.CASE_INSENSITIVE);
                if (pattern.matcher(lower).find()) {
                    matched.add(def.canonical);
                }
            }
        }
        return new ArrayList<>(matched);
    }
}
