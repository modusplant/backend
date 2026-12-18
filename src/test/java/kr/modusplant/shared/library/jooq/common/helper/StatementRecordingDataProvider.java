package kr.modusplant.shared.library.jooq.common.helper;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Result;
import org.jooq.SQLDialect;
import org.jooq.conf.RenderQuotedNames;
import org.jooq.conf.Settings;
import org.jooq.impl.DSL;
import org.jooq.tools.jdbc.MockConnection;
import org.jooq.tools.jdbc.MockDataProvider;
import org.jooq.tools.jdbc.MockExecuteContext;
import org.jooq.tools.jdbc.MockResult;

import java.util.*;
import java.util.stream.IntStream;

// 실행된 구문을 기록하고, 준비된 조회 결과를 실행 순서대로 반환
public final class StatementRecordingDataProvider implements MockDataProvider {
    private final List<RecordedStatement> recordedStatements = new ArrayList<>();
    private final Deque<Result<?>> preparedResults;

    private StatementRecordingDataProvider(List<Result<?>> preparedResults) {
        this.preparedResults = new ArrayDeque<>(preparedResults);
    }

    public static StatementRecordingDataProvider create(Result<?>... preparedResults) {
        return new StatementRecordingDataProvider(List.of(preparedResults));
    }

    // 행의 값은 조회 컬럼의 순서를 따름
    public static Result<?> createResult(Object[]... rows) {
        int columnCount = rows.length == 0 ? 1 : rows[0].length;
        Field<?>[] columns = IntStream.range(0, columnCount)
                .mapToObj(index -> DSL.field(DSL.name("column" + index), Object.class))
                .toArray(Field<?>[]::new);
        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        Result<Record> result = dsl.newResult(columns);
        for (Object[] row : rows) {
            Record record = dsl.newRecord(columns);
            record.fromArray(row);
            result.add(record);
        }
        return result;
    }

    // 기록된 SQL을 읽기 쉽도록 스키마와 따옴표를 생략하여 렌더링
    public DSLContext createDslContext() {
        Settings settings = new Settings()
                .withRenderSchema(false)
                .withRenderQuotedNames(RenderQuotedNames.NEVER);
        return DSL.using(new MockConnection(this), SQLDialect.POSTGRES, settings);
    }

    public List<RecordedStatement> getRecordedStatements() {
        return List.copyOf(recordedStatements);
    }

    public RecordedStatement getOnlyRecordedStatement() {
        if (recordedStatements.size() != 1) {
            throw new AssertionError("expected a single statement but recorded " + recordedStatements);
        }
        return recordedStatements.getFirst();
    }

    @Override
    public MockResult[] execute(MockExecuteContext context) {
        if (context.batch()) {
            return Arrays.stream(context.batchSQL())
                    .map(sql -> {
                        recordedStatements.add(new RecordedStatement(sql, List.of()));
                        return new MockResult(1);
                    })
                    .toArray(MockResult[]::new);
        }
        recordedStatements.add(new RecordedStatement(context.sql(), Arrays.asList(context.bindings())));
        if (!preparedResults.isEmpty()) {
            Result<?> preparedResult = preparedResults.removeFirst();
            return new MockResult[]{new MockResult(preparedResult.size(), preparedResult)};
        }
        return new MockResult[]{new MockResult(1)};
    }

    public record RecordedStatement(String sql, List<Object> bindings) {
    }
}
