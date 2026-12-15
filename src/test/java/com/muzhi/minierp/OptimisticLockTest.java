package com.muzhi.minierp;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.muzhi.minierp.config.MybatisPlusConfig;
import com.muzhi.minierp.controller.finance.FinanceValidation;
import com.muzhi.minierp.entity.finance.OrderPayment;
import com.muzhi.minierp.entity.product.Product;
import com.muzhi.minierp.enums.OrderEnum;
import com.muzhi.minierp.exception.BusinessException;
import com.muzhi.minierp.mapper.finance.OrderPaymentMapper;
import com.muzhi.minierp.mapper.product.ProductMapper;
import com.muzhi.minierp.vo.finance.OrderPaymentVO;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 验证项目乐观锁配置和真实 PostgreSQL 更新条件。
 *
 * @author Mr.Muzhi
 * @since 2026-12-15
 */
class OptimisticLockTest {

    @Test
    void reviewRequiresVersion() {
        OrderPaymentVO request = new OrderPaymentVO();
        request.setId(1L);
        request.setRejectReason("请补充凭证");
        assertThrows(BusinessException.class, () -> FinanceValidation.review(request));
        request.setVersion(-1);
        assertThrows(BusinessException.class, () -> FinanceValidation.reject(request));
        request.setVersion(Integer.MAX_VALUE);
        assertThrows(BusinessException.class, () -> FinanceValidation.review(request));
        request.setVersion(0);
        FinanceValidation.review(request);
        FinanceValidation.reject(request);
    }

    @Test
    void staleWritesCannotOverwriteSavedValues() throws Exception {
        try (EmbeddedPostgres postgres = EmbeddedPostgres.start()) {
            DataSource dataSource = postgres.getPostgresDatabase();
            Path schema = Path.of("docs/sql/schema.sql");
            String ddl = Files.readString(schema);
            try (Connection connection = dataSource.getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute(ddl);
                statement.execute("""
                        INSERT INTO product (id, category_id, code, name, status)
                        VALUES (1, 1, 'A', '商品', 'ENABLED')
                        """);
                statement.execute("""
                        INSERT INTO order_payment (id, order_id, category, amount, payment_account_id,
                            account_title, account_no, account_name, bank_name, source)
                        VALUES (1, 1, 'FULL', 10000, 1, '收款', '001', '户名', '银行', 'SALESPERSON')
                        """);
            }

            SqlSessionFactory factory = this.sessionFactory(dataSource);
            try (SqlSession session = factory.openSession(true)) {
                ProductMapper products = session.getMapper(ProductMapper.class);
                Product product = products.selectById(1L);
                Product stale = new Product();
                stale.setId(product.getId());
                stale.setVersion(product.getVersion());
                int changed = products.incrementVersion(product);
                assertEquals(1, changed);
                assertEquals(1, product.getVersion());
                int rejected = products.incrementVersion(stale);
                assertEquals(0, rejected);
                assertEquals(0, stale.getVersion());
                Product saved = products.selectById(1L);
                assertEquals(1, saved.getVersion());
                assertEquals("商品", saved.getName());

                OrderPaymentMapper payments = session.getMapper(OrderPaymentMapper.class);
                OrderPayment initial = payments.selectById(1L);
                Integer version = initial.getVersion();
                int accepted = this.updatePending(payments, version, "最新凭证");
                int outdated = this.updatePending(payments, version, "过期资料");
                assertEquals(1, accepted);
                assertEquals(0, outdated);
                OrderPayment latest = payments.selectById(1L);
                assertEquals("最新凭证", latest.getRemark());
                assertEquals(1, latest.getVersion());
            }
        }
    }

    private int updatePending(OrderPaymentMapper payments, Integer version, String remark) {
        LambdaUpdateWrapper<OrderPayment> update = Wrappers.lambdaUpdate();
        update.eq(OrderPayment::getId, 1L);
        update.eq(OrderPayment::getStatus, OrderEnum.PaymentStatus.PENDING.getCode());
        update.set(OrderPayment::getRemark, remark);
        OrderPayment audit = new OrderPayment();
        audit.setVersion(version);
        int updated = payments.update(audit, update);
        if (updated == 1) {
            assertEquals(version + 1, audit.getVersion());
        }
        return updated;
    }

    private SqlSessionFactory sessionFactory(DataSource dataSource) {
        MybatisPlusConfig config = new MybatisPlusConfig();
        JdbcTransactionFactory transactions = new JdbcTransactionFactory();
        Environment environment = new Environment("test", transactions, dataSource);
        MybatisConfiguration configuration = new MybatisConfiguration(environment);
        GlobalConfig global = GlobalConfigUtils.getGlobalConfig(configuration);
        global.getDbConfig().setLogicDeleteValue("true");
        global.getDbConfig().setLogicNotDeleteValue("false");
        global.setMetaObjectHandler(config.metaObjectHandler());
        configuration.addInterceptor(config.mybatisPlusInterceptor());
        configuration.addMapper(ProductMapper.class);
        configuration.addMapper(OrderPaymentMapper.class);
        MybatisSqlSessionFactoryBuilder builder = new MybatisSqlSessionFactoryBuilder();
        return builder.build(configuration);
    }
}
