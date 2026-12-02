package com.bigfito.elastiflix.search.strategy;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fusiona una lista léxica y una vectorial con Reciprocal Rank Fusion, sin llamar a Elasticsearch.
 *
 * <p>Cada aparición aporta {@code 1 / (60 + posición)}, con posiciones desde 1. El resultado se ordena por mayor
 * puntuación. Los empates se resuelven por la mejor posición en cualquiera de las dos listas y, si persisten,
 * por {@code id} ascendente. Después se conservan como máximo {@code k} películas.</p>
 */
public final class RrfFusion {

    private static final Comparator<Candidate> ORDER = Comparator
            .comparingDouble(Candidate::score).reversed()
            .thenComparingInt(Candidate::bestRank)
            .thenComparing(Candidate::movieId);

    private RrfFusion() {
    }

    /**
     * Fusiona las dos listas y corta el resultado al límite indicado.
     *
     * @param lexical resultados BM25 en el orden de Elasticsearch
     * @param vector  resultados k-NN en el orden de Elasticsearch
     * @param k       máximo de películas en el resultado
     * @return películas ordenadas por RRF, sin las posiciones de los componentes
     */
    public static List<RankedHit> fuse(List<RankedHit> lexical, List<RankedHit> vector, int k) {
        Map<String, Candidate> candidates = new LinkedHashMap<>();
        collect(candidates, lexical);
        collect(candidates, vector);
        return candidates.values().stream()
                .sorted(ORDER)
                .limit(k)
                .map(Candidate::toHit)
                .toList();
    }

    private static void collect(Map<String, Candidate> candidates, List<RankedHit> hits) {
        for (int index = 0; index < hits.size(); index++) {
            int rank = index + 1;
            RankedHit hit = hits.get(index);
            candidates.merge(hit.movie().id(), new Candidate(hit, rank),
                    (candidate, ignored) -> candidate.add(rank));
        }
    }

    private static double contribution(int rank) {
        return 1d / (Rrf.RANK_CONSTANT + rank);
    }

    private static final class Candidate {

        private final RankedHit hit;
        private double score;
        private int bestRank;

        private Candidate(RankedHit hit, int rank) {
            this.hit = hit;
            this.score = contribution(rank);
            this.bestRank = rank;
        }

        private Candidate add(int rank) {
            score += contribution(rank);
            bestRank = Math.min(bestRank, rank);
            return this;
        }

        private double score() {
            return score;
        }

        private int bestRank() {
            return bestRank;
        }

        private String movieId() {
            return hit.movie().id();
        }

        private RankedHit toHit() {
            return RankedHit.scored(hit.movie(), score);
        }
    }
}
