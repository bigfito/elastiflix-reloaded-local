package com.bigfito.elastiflix.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.elastic.clients.elasticsearch.core.MsearchRequest;
import co.elastic.clients.elasticsearch.core.MsearchResponse;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchItem;
import co.elastic.clients.elasticsearch.core.msearch.MultiSearchResponseItem;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.bigfito.elastiflix.core.model.Movie;
import com.bigfito.elastiflix.search.filter.FilterQueryBuilder;
import com.bigfito.elastiflix.search.strategy.HybridRequestBuilder;
import com.bigfito.elastiflix.search.strategy.LexicalQueryBuilder;
import com.bigfito.elastiflix.search.strategy.VectorRequestBuilder;
import com.bigfito.elastiflix.search.transport.SearchTransport;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Comprueba que {@link HybridEvalRunner} construye el {@code _msearch} de producción, fusiona con
 * {@code RrfFusion} y calcula las cuatro métricas con {@link RankMetrics}.
 */
class HybridEvalRunnerTest {

    @Test
    @DisplayName("ejecuta el _msearch de tamaño 100, fusiona con RrfFusion y conserva películas sin juicio")
    void shouldExecuteMsearchFuseWithRrfAndComputeMetrics() {
        // given
        SearchTransport transport = mock(SearchTransport.class);
        HybridRequestBuilder builder = new HybridRequestBuilder(
                new LexicalQueryBuilder(new FilterQueryBuilder()),
                new VectorRequestBuilder(new FilterQueryBuilder()));
        HybridEvalRunner runner = new HybridEvalRunner(builder, transport);

        // Léxica: [unrated#1, 597#2]; Vectorial: [597#1, 44918#2]
        // RRF: 597 suma 1/62 + 1/61 (1.º); unrated tiene 1/61 (mejor pos=1 -> 2.º); 44918 tiene 1/62 (3.º)
        MsearchResponse<Movie> msearchResponse = MsearchResponse.of(resp -> resp
                .took(5L)
                .responses(
                        successPart(List.of(hit("unrated", 8.0), hit("597", 5.0))),
                        successPart(List.of(hit("597", 0.95), hit("44918", 0.90)))));
        when(transport.msearch(any(MsearchRequest.class), eq(Movie.class))).thenReturn(msearchResponse);

        Judgment judgment = new Judgment(
                "es-plot-01", "es", "plot", "barco e iceberg", "597",
                Map.of("597", 3, "44918", 2));
        float[] vector = new float[1024];
        Arrays.fill(vector, 1f / 32f);

        // when
        ConfigResult result = runner.evaluate(
                EvalConfig.RRF_TITLE_256, "elastiflix-reloaded", List.of(judgment), Map.of("es-plot-01", vector));

        // then
        ArgumentCaptor<MsearchRequest> captor = ArgumentCaptor.forClass(MsearchRequest.class);
        verify(transport).msearch(captor.capture(), eq(Movie.class));
        assertThat(captor.getValue().searches()).hasSize(2);
        assertThat(captor.getValue().searches().get(0).body().size()).isEqualTo(EvalConfig.K);
        assertThat(captor.getValue().searches().get(1).body().retriever().knn().k()).isEqualTo(EvalConfig.K);
        assertThat(captor.getValue().searches().get(1).body().retriever().knn().queryVector()).hasSize(256);

        assertThat(result.hits(judgment).hits()).containsExactly(
                new RankEvalResult.RatedHit("597", 3),
                new RankEvalResult.RatedHit("unrated", null),
                new RankEvalResult.RatedHit("44918", 2));
        assertThat(result.score(Metric.MRR)).isCloseTo(1.0, within(1e-12));
        assertThat(result.score(Metric.PRECISION)).isCloseTo(2.0 / 3.0, within(1e-12));
        assertThat(result.score(Metric.RECALL)).isCloseTo(1.0, within(1e-12));
        assertThat(result.targetRank(judgment)).isEqualTo(1);
    }

    @Test
    @DisplayName("rechaza configuraciones que no sean híbridas")
    void shouldRejectNonHybridConfiguration() {
        // given
        SearchTransport transport = mock(SearchTransport.class);
        HybridRequestBuilder builder = new HybridRequestBuilder(
                new LexicalQueryBuilder(new FilterQueryBuilder()),
                new VectorRequestBuilder(new FilterQueryBuilder()));
        HybridEvalRunner runner = new HybridEvalRunner(builder, transport);

        // when / then
        assertThatThrownBy(() -> runner.evaluate(EvalConfig.BM25_TITLE, "alias", List.of(), Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static MultiSearchResponseItem<Movie> successPart(List<Hit<Movie>> hits) {
        MultiSearchItem<Movie> item = MultiSearchItem.of(part -> part
                .took(2L)
                .timedOut(false)
                .shards(shards -> shards.total(1).successful(1).failed(0))
                .hits(metadata -> metadata.hits(hits)));
        return MultiSearchResponseItem.of(wrapper -> wrapper.result(item));
    }

    private static Hit<Movie> hit(String id, double score) {
        return Hit.<Movie>of(builder -> builder
                .index("idx")
                .id(id)
                .score(score)
                .source(Movie.identified(id)));
    }
}
