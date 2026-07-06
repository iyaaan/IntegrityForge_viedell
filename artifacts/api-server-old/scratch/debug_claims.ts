import { extractScientificConceptsFromText } from '../src/lib/insight/taxonomy';

const sentA = "In this experiment, we propose a novel explainable AI system for medical diagnosis.";
const sentB = "Our findings suggest that existing explainability systems fail under high-throughput clinical scenarios.";

console.log("Concepts from A:", extractScientificConceptsFromText(sentA));
console.log("Concepts from B:", extractScientificConceptsFromText(sentB));

const shared = extractScientificConceptsFromText(sentA).filter(c => extractScientificConceptsFromText(sentB).includes(c));
console.log("Shared:", shared);
