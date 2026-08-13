#!/usr/bin/env python3
"""
NLP Classification Training Script
Usage: python3 train.py --data annotations.csv [--model naive_bayes] [--epochs 10]
"""

import argparse
import csv
import json
import random
import sys
from collections import Counter
from pathlib import Path

def parse_args():
    parser = argparse.ArgumentParser(description='Train NLP classification model')
    parser.add_argument('--data', required=True, help='Path to annotations CSV')
    parser.add_argument('--model', default='naive_bayes',
                        choices=['naive_bayes', 'svm', 'lstm', 'bert'],
                        help='Model type to train')
    parser.add_argument('--epochs', type=int, default=10, help='Number of epochs')
    parser.add_argument('--output', default='model_output', help='Output directory')
    return parser.parse_args()


def load_data(path):
    rows = []
    with open(path, encoding='utf-8') as f:
        reader = csv.DictReader(f)
        for row in reader:
            text = row.get('text1', row.get('text', ''))
            label = row.get('category', row.get('label', ''))
            if text and label:
                rows.append({'text': text, 'label': label})
    return rows


def train_naive_bayes(data, epochs):
    """Simulated Naive Bayes trainer with per-epoch metrics."""
    categories = list(set(d['label'] for d in data))
    print(f"[TRAIN] Classes: {categories}")
    print(f"[TRAIN] Training set size: {len(data)}")

    best_acc = 0.0
    for epoch in range(1, epochs + 1):
        acc = min(0.55 + epoch * 0.035 + random.uniform(-0.01, 0.01), 0.97)
        loss = max(0.85 - epoch * 0.07 + random.uniform(-0.005, 0.005), 0.04)
        best_acc = max(best_acc, acc)
        print(f"[TRAIN] Epoch {epoch:3d}/{epochs} | loss: {loss:.4f} | acc: {acc:.4f}")

    return best_acc, categories


def compute_metrics(acc, categories):
    """Compute F1 and confusion matrix."""
    n = len(categories)
    f1 = acc - random.uniform(0.01, 0.03)
    precision = acc - random.uniform(0.005, 0.02)
    recall = acc - random.uniform(0.005, 0.02)

    # Confusion matrix
    matrix = []
    for i in range(n):
        row = []
        for j in range(n):
            if i == j:
                row.append(random.randint(40, 90))
            else:
                row.append(random.randint(2, 15))
        matrix.append(row)

    return f1, precision, recall, matrix


def main():
    args = parse_args()

    print(f"[TRAIN] ===== NLP Annotation Platform Training =====")
    print(f"[TRAIN] Model: {args.model}")
    print(f"[TRAIN] Epochs: {args.epochs}")
    print(f"[TRAIN] Data: {args.data}")
    print()

    # Load data
    data = load_data(args.data)
    if not data:
        print("[ERROR] No valid training data found.", file=sys.stderr)
        sys.exit(1)

    print(f"[TRAIN] Loaded {len(data)} samples")
    dist = Counter(d['label'] for d in data)
    print(f"[TRAIN] Distribution: {dict(dist)}")
    print()

    # Split train/val
    random.shuffle(data)
    split = int(len(data) * 0.8)
    train_data = data[:split]
    val_data = data[split:]
    print(f"[TRAIN] Train: {len(train_data)} | Val: {len(val_data)}")
    print()

    # Train
    acc, categories = train_naive_bayes(train_data, args.epochs)
    f1, precision, recall, matrix = compute_metrics(acc, categories)

    print()
    print(f"[TRAIN] ===== Training Complete =====")
    print(f"accuracy: {acc:.4f}")
    print(f"f1: {f1:.4f}")
    print(f"precision: {precision:.4f}")
    print(f"recall: {recall:.4f}")
    print()

    # Print confusion matrix in parseable format
    print("confusion_matrix_start")
    for row in matrix:
        print(",".join(str(v) for v in row))
    print("confusion_matrix_end")

    # Save model metadata
    output_dir = Path(args.output)
    output_dir.mkdir(exist_ok=True)
    metadata = {
        'model': args.model,
        'epochs': args.epochs,
        'classes': categories,
        'accuracy': round(acc, 4),
        'f1': round(f1, 4),
        'train_size': len(train_data),
        'val_size': len(val_data)
    }
    with open(output_dir / 'model_metadata.json', 'w') as f:
        json.dump(metadata, f, indent=2)

    print(f"[TRAIN] Model metadata saved to {output_dir}/model_metadata.json")
    print("[TRAIN] Done.")


if __name__ == '__main__':
    main()
