package cn.coreqi.snakerflow.repository;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import javax.sql.DataSource;
import cn.coreqi.snakerflow.repository.dialect.Dialect;
import cn.coreqi.snakerflow.repository.jdbc.JdbcHelper;
import cn.coreqi.snakerflow.common.exception.SnakerException;
import cn.coreqi.snakerflow.common.util.ClassHelper;
import cn.coreqi.snakerflow.common.util.StringHelper;
import cn.coreqi.snakerflow.domain.entity.Process;
import cn.coreqi.snakerflow.domain.entity.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 抽象数据库访问基类（所有访问方式的统一基类）。
 *
 * <p>职责：
 * <ul>
 *     <li>持有全部 SQL 常量、方言管理与分页查询的共享逻辑；</li>
 *     <li>集中实现各实体的保存 / 更新 / 删除 / 查询方法（按 {@code isORM()} 在 JDBC 与 ORM 间分支）；
 *         这些方法只依赖 5 个执行原语（{@code getConnection}/{@code executeSql}/{@code persistEntity}/
 *         {@code queryObject}/{@code queryList}/{@code queryCount}），具体执行由子类落地；</li>
 *     <li>JDBC 系子类（{@code JdbcAccess}/{@code SpringJdbcAccess}/{@code MybatisAccess}）复用同一套
 *         实体方法，仅通过注入不同 {@code JdbcExecutor} 切换底层执行方式。</li>
 * </ul>
 * 由此将原先按实体拆分的 6 层继承链（surrogate→history→task→order→process）扁平化为本单一基类，
 * 继承深度由 7 层降至 2 层。</p>
 *
 * @author yuqs
 * @since 1.0
 */
public abstract class AbstractDBAccess implements DBAccess {
    private static final Logger log = LoggerFactory.getLogger(AbstractDBAccess.class);

    protected static final String PROCESS_INSERT = "insert into wf_process (id,name,display_Name,type,instance_Url,state,version,create_Time,creator) values (?,?,?,?,?,?,?,?,?)";
    protected static final String PROCESS_UPDATE = "update wf_process set name=?, display_Name=?,state=?,instance_Url=?,create_Time=?,creator=? where id=? ";
    protected static final String PROCESS_DELETE = "delete from wf_process where id = ?";
    protected static final String PROCESS_UPDATE_BLOB = "update wf_process set content=? where id=?";
    protected static final String PROCESS_UPDATE_TYPE = "update wf_process set type=? where id=?";

    protected static final String ORDER_INSERT = "insert into wf_order (id,process_Id,creator,create_Time,parent_Id,parent_Node_Name,expire_Time,last_Update_Time,last_Updator,order_No,variable,version) values (?,?,?,?,?,?,?,?,?,?,?,?)";
    protected static final String ORDER_UPDATE = "update wf_order set last_Updator=?, last_Update_Time=?, variable = ?, expire_Time=?, version = version + 1 where id=? and version = ?";
    protected static final String ORDER_DELETE = "delete from wf_order where id = ?";
    protected static final String ORDER_HISTORY_INSERT = "insert into wf_hist_order (id,process_Id,order_State,creator,create_Time,end_Time,parent_Id,expire_Time,order_No,variable) values (?,?,?,?,?,?,?,?,?,?)";
    protected static final String ORDER_HISTORY_UPDATE = "update wf_hist_order set order_State = ?, end_Time = ?, variable = ? where id = ? ";
    protected static final String ORDER_HISTORY_DELETE = "delete from wf_hist_order where id = ?";

    protected static final String CCORDER_INSERT = "insert into wf_cc_order (order_Id, actor_Id, creator, create_Time, status) values (?, ?, ?, ?, ?)";
    protected static final String CCORDER_UPDATE = "update wf_cc_order set status = ?, finish_Time = ? where order_Id = ? and actor_Id = ?";
    protected static final String CCORDER_DELETE = "delete from wf_cc_order where order_Id = ? and actor_Id = ?";

    protected static final String TASK_INSERT = "insert into wf_task (id,order_Id,task_Name,display_Name,task_Type,perform_Type,operator,create_Time,finish_Time,expire_Time,action_Url,parent_Task_Id,variable,version) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
    protected static final String TASK_UPDATE = "update wf_task set finish_Time=?, operator=?, variable=?, expire_Time=?, action_Url=?, version = version + 1 where id=? and version = ?";
    protected static final String TASK_DELETE = "delete from wf_task where id = ?";
    protected static final String TASK_HISTORY_INSERT = "insert into wf_hist_task (id,order_Id,task_Name,display_Name,task_Type,perform_Type,task_State,operator,create_Time,finish_Time,expire_Time,action_Url,parent_Task_Id,variable) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
    protected static final String TASK_HISTORY_DELETE = "delete from wf_hist_task where id = ?";

    protected static final String TASK_ACTOR_INSERT = "insert into wf_task_actor (task_Id, actor_Id) values (?, ?)";
    protected static final String TASK_ACTOR_DELETE = "delete from wf_task_actor where task_Id = ?";
    protected static final String TASK_ACTOR_REDUCE = "delete from wf_task_actor where task_Id = ? and actor_Id = ?";
    protected static final String TASK_ACTOR_HISTORY_INSERT = "insert into wf_hist_task_actor (task_Id, actor_Id) values (?, ?)";
    protected static final String TASK_ACTOR_HISTORY_DELETE = "delete from wf_hist_task_actor where task_Id = ?";

    protected static final String QUERY_VERSION = "select max(version) from wf_process ";
    protected static final String QUERY_PROCESS = "select id,name,display_Name,type,instance_Url,state, content, version,create_Time,creator from wf_process ";
    protected static final String QUERY_ORDER = "select o.id,o.process_Id,o.creator,o.create_Time,o.parent_Id,o.parent_Node_Name,o.expire_Time,o.last_Update_Time,o.last_Updator,o.priority,o.order_No,o.variable, o.version from wf_order o ";
    protected static final String QUERY_TASK = "select id,order_Id,task_Name,display_Name,task_Type,perform_Type,operator,create_Time,finish_Time,expire_Time,action_Url,parent_Task_Id,variable, version from wf_task ";
    protected static final String QUERY_TASK_ACTOR = "select task_Id, actor_Id from wf_task_actor ";
    protected static final String QUERY_CCORDER = "select order_Id, actor_Id, creator, create_Time, finish_Time, status from wf_cc_order ";

    protected static final String QUERY_HIST_ORDER = "select o.id,o.process_Id,o.order_State,o.priority,o.creator,o.create_Time,o.end_Time,o.parent_Id,o.expire_Time,o.order_No,o.variable from wf_hist_order o ";
    protected static final String QUERY_HIST_TASK = "select id,order_Id,task_Name,display_Name,task_Type,perform_Type,task_State,operator,create_Time,finish_Time,expire_Time,action_Url,parent_Task_Id,variable from wf_hist_task ";
    protected static final String QUERY_HIST_TASK_ACTOR = "select task_Id, actor_Id from wf_hist_task_actor ";

    protected static final String SURROGATE_INSERT = "insert into wf_surrogate (id, process_Name, operator, surrogate, odate, sdate, edate, state) values (?,?,?,?,?,?,?)";
    protected static final String SURROGATE_UPDATE = "update wf_surrogate set process_Name=?, surrogate=?, odate=?, sdate=?, edate=?, state=? where id = ?";
    protected static final String SURROGATE_DELETE = "delete from wf_surrogate where id = ?";
    protected static final String SURROGATE_QUERY = "select id, process_Name, operator, surrogate, odate, sdate, edate, state from wf_surrogate";

    protected DataSource dataSource;
    protected Dialect dialect;

    public void setDataSource(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public DataSource getDataSource() {
        return this.dataSource;
    }

    public void setDialect(Dialect dialect) {
        this.dialect = dialect;
    }

    /**
     * 是否为 ORM 框架，用以标识对象直接持久化。JDBC 系默认 false，Hibernate 覆写为 true。
     */
    public boolean isORM() {
        return false;
    }

    public void initialize(Object accessObject) {
    }

    /* ===================== 执行原语（由子类落地） ===================== */

    protected abstract Connection getConnection() throws SQLException;

    /**
     * 释放连接。默认空实现（Hibernate / MyBatis 的连接由各自会话管理）；JDBC 系覆写为 executor 释放。
     */
    protected void releaseConnection(Connection conn) {
    }

    /**
     * 以 JDBC 方式执行 INSERT / UPDATE / DELETE（对应 isORM()=false 分支）。
     */
    protected abstract void executeSql(String sql, Object[] args, int[] types);

    /**
     * 批量执行原语（对应 isORM()=false 分支）。非 ORM 访问层使用 JDBC addBatch/executeBatch。
     * 默认实现抛出 UnsupportedOperationException，仅由 JDBC 系子类覆写；ORM 分支的批量写入走
     * {@code persistEntity} 循环，不会触及本方法。
     */
    protected void executeBatch(String sql, List<Object[]> batchArgs, int[] types) {
        throw new UnsupportedOperationException("executeBatch requires a JDBC-based access implementation");
    }

    /**
     * 以 ORM 方式持久化对象（对应 isORM()=true 分支）。JDBC 系为空操作，Hibernate 实现为 session.merge。
     */
    protected abstract void persistEntity(Object entity);

    public abstract <T> T queryObject(Class<T> clazz, String sql, Object... args);

    public abstract <T> List<T> queryList(Class<T> clazz, String sql, Object... args);

    protected abstract Object queryCount(String sql, Object... args);

    /* ===================== 共享逻辑 ===================== */

    protected Dialect getDialect() {
        if (dialect != null) return dialect;
        try {
            dialect = JdbcHelper.getDialect(getConnection());
        } catch (Exception e) {
            log.error("Unable to find the available dialect.Please configure dialect to snaker.xml");
        }
        return dialect;
    }

    public <T> List<T> queryList(Page<T> page, QueryFilter filter, Class<T> clazz, String sql, Object... args) {
        String orderby = StringHelper.buildPageOrder(filter.getOrder(), filter.getOrderBy());
        String querySQL = sql + orderby;
        if (page == null) {
            return queryList(clazz, querySQL, args);
        }
        String countSQL = "select count(1) from (" + sql + ") c ";
        querySQL = getDialect().getPageSql(querySQL, page);
        if (log.isDebugEnabled()) {
            log.debug("查询分页countSQL=\n" + countSQL);
            log.debug("查询分页querySQL=\n" + querySQL);
        }
        try {
            Object count = queryCount(countSQL, args);
            List<T> list = queryList(clazz, querySQL, args);
            if (list == null) list = Collections.emptyList();
            page.setResult(list);
            page.setTotalCount(ClassHelper.castLong(count));
            return list;
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    public void runScript() {
        Connection conn = null;
        try {
            conn = getConnection();
            if (JdbcHelper.isExec(conn)) {
                log.info("script has completed execution.skip this step");
                return;
            }
            String databaseType = JdbcHelper.getDatabaseType(conn);
            String schema = "db/core/schema-" + databaseType + ".sql";
            ScriptRunner runner = new ScriptRunner(conn, true);
            runner.runScript(schema);
        } catch (Exception e) {
            throw new SnakerException(e);
        } finally {
            releaseConnection(conn);
        }
    }

    /* ===================== surrogate 实体 ===================== */

    public void saveSurrogate(Surrogate surrogate) {
        if (isORM()) {
            persistEntity(surrogate);
        } else {
            Object[] args = new Object[]{surrogate.getId(), surrogate.getProcessName(), surrogate.getOperator(),
                    surrogate.getSurrogate(), surrogate.getOdate(), surrogate.getSdate(), surrogate.getEdate(),
                    surrogate.getState()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                    Types.VARCHAR, Types.INTEGER};
            executeSql(SURROGATE_INSERT, args, type);
        }
    }

    public void updateSurrogate(Surrogate surrogate) {
        if (isORM()) {
            persistEntity(surrogate);
        } else {
            Object[] args = new Object[]{surrogate.getProcessName(), surrogate.getSurrogate(), surrogate.getOdate(),
                    surrogate.getSdate(), surrogate.getEdate(), surrogate.getState(), surrogate.getId()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                    Types.INTEGER, Types.VARCHAR};
            executeSql(SURROGATE_UPDATE, args, type);
        }
    }

    public void deleteSurrogate(Surrogate surrogate) {
        if (!isORM()) {
            executeSql(SURROGATE_DELETE, new Object[]{surrogate.getId()}, new int[]{Types.VARCHAR});
        }
    }

    public Surrogate getSurrogate(String id) {
        return queryObject(Surrogate.class, SURROGATE_QUERY + " where id = ?", id);
    }

    public List<Surrogate> getSurrogate(Page<Surrogate> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder(SURROGATE_QUERY);
        sql.append(" where 1=1 and state = 1 ");
        List<Object> paramList = new java.util.ArrayList<>();
        if (filter.getNames() != null && filter.getNames().length > 0) {
            sql.append(" and process_Name in(");
            for (int i = 0; i < filter.getNames().length; i++) {
                sql.append("?,");
                paramList.add(filter.getNames()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getOperators() != null && filter.getOperators().length > 0) {
            sql.append(" and operator in (");
            for (String actor : filter.getOperators()) {
                sql.append("?,");
                paramList.add(actor);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (StringHelper.isNotEmpty(filter.getOperateTime())) {
            sql.append(" and sdate <= ? and edate >= ? ");
            paramList.add(filter.getOperateTime());
            paramList.add(filter.getOperateTime());
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.DESC);
            filter.setOrderBy("sdate");
        }
        return queryList(page, filter, Surrogate.class, sql.toString(), paramList.toArray());
    }

    /* ===================== history 实体 ===================== */

    public void saveHistory(HistoryOrder order) {
        if (isORM()) {
            persistEntity(order);
        } else {
            Object[] args = new Object[]{order.getId(), order.getProcessId(), order.getOrderState(), order.getCreator(),
                    order.getCreateTime(), order.getEndTime(), order.getParentId(), order.getExpireTime(), order.getOrderNo(), order.getVariable()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.INTEGER, Types.VARCHAR,
                    Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR};
            executeSql(ORDER_HISTORY_INSERT, args, type);
        }
    }

    public void updateHistory(HistoryOrder order) {
        if (isORM()) {
            persistEntity(order);
        } else {
            Object[] args = new Object[]{order.getOrderState(), order.getEndTime(), order.getVariable(), order.getId()};
            int[] type = new int[]{Types.INTEGER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR};
            executeSql(ORDER_HISTORY_UPDATE, args, type);
        }
    }

    public void deleteHistoryOrder(HistoryOrder historyOrder) {
        if (!isORM()) {
            executeSql(ORDER_HISTORY_DELETE, new Object[]{historyOrder.getId()}, new int[]{Types.VARCHAR});
        }
    }

    public void saveHistory(HistoryTask task) {
        if (isORM()) {
            persistEntity(task);
            if (task.getActorIds() != null) {
                for (String actorId : task.getActorIds()) {
                    if (StringHelper.isEmpty(actorId)) continue;
                    HistoryTaskActor hist = new HistoryTaskActor();
                    hist.setActorId(actorId);
                    hist.setTaskId(task.getId());
                    persistEntity(hist);
                }
            }
        } else {
            Object[] args = new Object[]{task.getId(), task.getOrderId(), task.getTaskName(), task.getDisplayName(), task.getTaskType(),
                    task.getPerformType(), task.getTaskState(), task.getOperator(), task.getCreateTime(), task.getFinishTime(),
                    task.getExpireTime(), task.getActionUrl(), task.getParentTaskId(), task.getVariable()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.INTEGER,
                    Types.INTEGER, Types.INTEGER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR};
            executeSql(TASK_HISTORY_INSERT, args, type);
            if (task.getActorIds() != null) {
                for (String actorId : task.getActorIds()) {
                    if (StringHelper.isEmpty(actorId)) continue;
                    executeSql(TASK_ACTOR_HISTORY_INSERT, new Object[]{task.getId(), actorId}, new int[]{Types.VARCHAR, Types.VARCHAR});
                }
            }
        }
    }

    public void deleteHistoryTask(HistoryTask historyTask) {
        if (!isORM()) {
            Object[] args = new Object[]{historyTask.getId()};
            int[] type = new int[]{Types.VARCHAR};
            executeSql(TASK_ACTOR_HISTORY_DELETE, args, type);
            executeSql(TASK_HISTORY_DELETE, args, type);
        }
    }

    public HistoryOrder getHistOrder(String orderId) {
        return queryObject(HistoryOrder.class, QUERY_HIST_ORDER + " where id = ?", orderId);
    }

    public HistoryTask getHistTask(String taskId) {
        return queryObject(HistoryTask.class, QUERY_HIST_TASK + " where id = ?", taskId);
    }

    public List<HistoryTaskActor> getHistTaskActorsByTaskId(String taskId) {
        return queryList(HistoryTaskActor.class, QUERY_HIST_TASK_ACTOR + " where task_Id = ?", taskId);
    }

    public List<HistoryOrder> getHistoryOrders(Page<HistoryOrder> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder(QUERY_HIST_ORDER);
        sql.append(" left join wf_process p on p.id = o.process_id ");
        sql.append(" where 1=1 ");
        List<Object> paramList = new java.util.ArrayList<>();
        if (filter.getOperators() != null && filter.getOperators().length > 0) {
            sql.append(" and o.creator in(");
            for (int i = 0; i < filter.getOperators().length; i++) {
                sql.append("?,");
                paramList.add(filter.getOperators()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getNames() != null && filter.getNames().length > 0) {
            sql.append(" and p.name in(");
            for (int i = 0; i < filter.getNames().length; i++) {
                sql.append("?,");
                paramList.add(filter.getNames()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (StringHelper.isNotEmpty(filter.getProcessId())) {
            sql.append(" and o.process_Id = ? ");
            paramList.add(filter.getProcessId());
        }
        if (StringHelper.isNotEmpty(filter.getProcessType())) {
            sql.append(" and p.type = ? ");
            paramList.add(filter.getProcessType());
        }
        if (StringHelper.isNotEmpty(filter.getDisplayName())) {
            sql.append(" and p.display_Name like ?");
            paramList.add("%" + filter.getDisplayName() + "%");
        }
        if (StringHelper.isNotEmpty(filter.getParentId())) {
            sql.append(" and o.parent_Id = ? ");
            paramList.add(filter.getParentId());
        }
        if (filter.getState() != null) {
            sql.append(" and o.order_State = ? ");
            paramList.add(filter.getState());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeStart())) {
            sql.append(" and o.create_Time >= ? ");
            paramList.add(filter.getCreateTimeStart());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeEnd())) {
            sql.append(" and o.create_Time <= ? ");
            paramList.add(filter.getCreateTimeEnd());
        }
        if (StringHelper.isNotEmpty(filter.getOrderNo())) {
            sql.append(" and o.order_No = ? ");
            paramList.add(filter.getOrderNo());
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.DESC);
            filter.setOrderBy("o.create_Time");
        }
        return queryList(page, filter, HistoryOrder.class, sql.toString(), paramList.toArray());
    }

    public List<HistoryTask> getHistoryTasks(Page<HistoryTask> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder(QUERY_HIST_TASK);
        boolean isFetchActor = filter.getOperators() != null && filter.getOperators().length > 0;
        if (isFetchActor) {
            sql.append(" left join wf_hist_task_actor ta on ta.task_id = id ");
        }
        sql.append(" where 1=1 ");
        List<Object> paramList = new java.util.ArrayList<>();
        if (StringHelper.isNotEmpty(filter.getOrderId())) {
            sql.append(" and order_Id = ? ");
            paramList.add(filter.getOrderId());
        }
        if (isFetchActor) {
            sql.append(" and ta.actor_Id in (");
            for (int i = 0; i < filter.getOperators().length; i++) {
                sql.append("?,");
                paramList.add(filter.getOperators()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getNames() != null && filter.getNames().length > 0) {
            sql.append(" and task_Name in (");
            for (int i = 0; i < filter.getNames().length; i++) {
                sql.append("?,");
                paramList.add(filter.getNames()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeStart())) {
            sql.append(" and create_Time >= ? ");
            paramList.add(filter.getCreateTimeStart());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeEnd())) {
            sql.append(" and create_Time <= ? ");
            paramList.add(filter.getCreateTimeEnd());
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.DESC);
            filter.setOrderBy("finish_Time");
        }
        return queryList(page, filter, HistoryTask.class, sql.toString(), paramList.toArray());
    }

    public List<WorkItem> getWorkItems(Page<WorkItem> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder();
        sql.append(" select distinct o.process_Id, t.order_Id, t.id as id, t.id as task_Id, p.display_Name as process_Name, p.instance_Url, o.parent_Id, o.creator, ");
        sql.append(" o.create_Time as order_Create_Time, o.expire_Time as order_Expire_Time, o.order_No, o.variable as order_Variable, ");
        sql.append(" t.display_Name as task_Name, t.task_Name as task_Key, t.task_Type, t.perform_Type, t.operator, t.action_Url, ");
        sql.append(" t.create_Time as task_Create_Time, t.finish_Time as task_End_Time, t.expire_Time as task_Expire_Time, t.variable as task_Variable ");
        sql.append(" from wf_task t ");
        sql.append(" left join wf_order o on t.order_id = o.id ");
        sql.append(" left join wf_task_actor ta on ta.task_id=t.id ");
        sql.append(" left join wf_process p on p.id = o.process_id ");
        sql.append(" where 1=1 ");

        List<Object> paramList = new java.util.ArrayList<>();
        if (filter.getOperators() != null && filter.getOperators().length > 0) {
            sql.append(" and ta.actor_Id in (");
            for (String actor : filter.getOperators()) {
                sql.append("?,");
                paramList.add(actor);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (StringHelper.isNotEmpty(filter.getProcessId())) {
            sql.append(" and o.process_Id = ?");
            paramList.add(filter.getProcessId());
        }
        if (StringHelper.isNotEmpty(filter.getDisplayName())) {
            sql.append(" and p.display_Name like ?");
            paramList.add("%" + filter.getDisplayName() + "%");
        }
        if (StringHelper.isNotEmpty(filter.getParentId())) {
            sql.append(" and o.parent_Id = ? ");
            paramList.add(filter.getParentId());
        }
        if (StringHelper.isNotEmpty(filter.getOrderId())) {
            sql.append(" and t.order_id = ? ");
            paramList.add(filter.getOrderId());
        }
        if (filter.getNames() != null && filter.getNames().length > 0) {
            sql.append(" and t.task_Name in (");
            for (int i = 0; i < filter.getNames().length; i++) {
                sql.append("?,");
                paramList.add(filter.getNames()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getTaskType() != null) {
            sql.append(" and t.task_Type = ? ");
            paramList.add(filter.getTaskType());
        }
        if (filter.getPerformType() != null) {
            sql.append(" and t.perform_Type = ? ");
            paramList.add(filter.getPerformType());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeStart())) {
            sql.append(" and t.create_Time >= ? ");
            paramList.add(filter.getCreateTimeStart());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeEnd())) {
            sql.append(" and t.create_Time <= ? ");
            paramList.add(filter.getCreateTimeEnd());
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.DESC);
            filter.setOrderBy("t.create_Time");
        }
        return queryList(page, filter, WorkItem.class, sql.toString(), paramList.toArray());
    }

    public List<HistoryOrder> getCCWorks(Page<HistoryOrder> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder();
        sql.append(" select id,process_Id,order_State,priority,cc.creator,cc.create_Time,end_Time,parent_Id,expire_Time,order_No,variable ");
        sql.append(" from wf_cc_order cc ");
        sql.append(" left join wf_hist_order o on cc.order_id = o.id ");
        sql.append(" where 1=1 ");

        List<Object> paramList = new java.util.ArrayList<>();
        if (filter.getOperators() != null && filter.getOperators().length > 0) {
            sql.append(" and cc.actor_Id in(");
            for (int i = 0; i < filter.getOperators().length; i++) {
                sql.append("?,");
                paramList.add(filter.getOperators()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getState() != null) {
            sql.append(" and cc.status = ? ");
            paramList.add(filter.getState());
        }
        if (StringHelper.isNotEmpty(filter.getProcessId())) {
            sql.append(" and process_Id = ? ");
            paramList.add(filter.getProcessId());
        }
        if (StringHelper.isNotEmpty(filter.getParentId())) {
            sql.append(" and parent_Id = ? ");
            paramList.add(filter.getParentId());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeStart())) {
            sql.append(" and cc.create_Time >= ? ");
            paramList.add(filter.getCreateTimeStart());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeEnd())) {
            sql.append(" and cc.create_Time <= ? ");
            paramList.add(filter.getCreateTimeEnd());
        }
        if (StringHelper.isNotEmpty(filter.getOrderNo())) {
            sql.append(" and order_No = ? ");
            paramList.add(filter.getOrderNo());
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.DESC);
            filter.setOrderBy("cc.create_Time");
        }
        return queryList(page, filter, HistoryOrder.class, sql.toString(), paramList.toArray());
    }

    public List<WorkItem> getHistoryWorkItems(Page<WorkItem> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder();
        sql.append(" select distinct o.process_Id, t.order_Id, t.id as id, t.id as task_Id, p.display_Name as process_Name, p.instance_Url, o.parent_Id, o.creator, ");
        sql.append(" o.create_Time as order_Create_Time, o.expire_Time as order_Expire_Time, o.order_No, o.variable as order_Variable, ");
        sql.append(" t.display_Name as task_Name, t.task_Name as task_Key, t.task_Type, t.perform_Type,t.operator, t.action_Url, ");
        sql.append(" t.create_Time as task_Create_Time, t.finish_Time as task_End_Time, t.expire_Time as task_Expire_Time, t.variable as task_Variable ");
        sql.append(" from wf_hist_task t ");
        sql.append(" left join wf_hist_order o on t.order_id = o.id ");
        sql.append(" left join wf_hist_task_actor ta on ta.task_id=t.id ");
        sql.append(" left join wf_process p on p.id = o.process_id ");
        sql.append(" where 1=1 ");
        List<Object> paramList = new java.util.ArrayList<>();
        if (filter.getOperators() != null && filter.getOperators().length > 0) {
            sql.append(" and ta.actor_Id in (");
            for (String actor : filter.getOperators()) {
                sql.append("?,");
                paramList.add(actor);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (StringHelper.isNotEmpty(filter.getProcessId())) {
            sql.append(" and o.process_Id = ?");
            paramList.add(filter.getProcessId());
        }
        if (StringHelper.isNotEmpty(filter.getDisplayName())) {
            sql.append(" and p.display_Name like ?");
            paramList.add("%" + filter.getDisplayName() + "%");
        }
        if (StringHelper.isNotEmpty(filter.getParentId())) {
            sql.append(" and o.parent_Id = ? ");
            paramList.add(filter.getParentId());
        }
        if (StringHelper.isNotEmpty(filter.getOrderId())) {
            sql.append(" and t.order_id = ? ");
            paramList.add(filter.getOrderId());
        }
        if (filter.getNames() != null && filter.getNames().length > 0) {
            sql.append(" and t.task_Name in (");
            for (int i = 0; i < filter.getNames().length; i++) {
                sql.append("?,");
                paramList.add(filter.getNames()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getTaskType() != null) {
            sql.append(" and t.task_Type = ? ");
            paramList.add(filter.getTaskType());
        }
        if (filter.getPerformType() != null) {
            sql.append(" and t.perform_Type = ? ");
            paramList.add(filter.getPerformType());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeStart())) {
            sql.append(" and t.create_Time >= ? ");
            paramList.add(filter.getCreateTimeStart());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeEnd())) {
            sql.append(" and t.create_Time <= ? ");
            paramList.add(filter.getCreateTimeEnd());
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.DESC);
            filter.setOrderBy("t.create_Time");
        }
        return queryList(page, filter, WorkItem.class, sql.toString(), paramList.toArray());
    }

    /* ===================== task 实体 ===================== */

    public void saveTask(Task task) {
        if (isORM()) {
            persistEntity(task);
        } else {
            Object[] args = new Object[]{task.getId(), task.getOrderId(), task.getTaskName(), task.getDisplayName(), task.getTaskType(),
                    task.getPerformType(), task.getOperator(), task.getCreateTime(), task.getFinishTime(),
                    task.getExpireTime(), task.getActionUrl(), task.getParentTaskId(), task.getVariable(), task.getVersion()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.INTEGER,
                    Types.INTEGER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                    Types.VARCHAR, Types.VARCHAR, Types.INTEGER};
            executeSql(TASK_INSERT, args, type);
        }
    }

    public void saveTaskActor(TaskActor taskActor) {
        if (isORM()) {
            persistEntity(taskActor);
        } else {
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR};
            executeSql(TASK_ACTOR_INSERT, new Object[]{taskActor.getTaskId(), taskActor.getActorId()}, type);
        }
    }

    /**
     * 批量保存任务对象（会签/加签场景下按参与者个数生成的多个任务）。
     * ORM 分支逐条 persistEntity；非 ORM 分支通过 {@code executeBatch} 一次性提交，减少网络往返。
     */
    public void saveTasks(List<Task> tasks) {
        if (tasks == null || tasks.isEmpty()) return;
        if (isORM()) {
            for (Task t : tasks) persistEntity(t);
            return;
        }
        List<Object[]> batchArgs = new ArrayList<Object[]>(tasks.size());
        int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.INTEGER,
                Types.INTEGER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                Types.VARCHAR, Types.VARCHAR, Types.INTEGER};
        for (Task t : tasks) {
            batchArgs.add(new Object[]{t.getId(), t.getOrderId(), t.getTaskName(), t.getDisplayName(), t.getTaskType(),
                    t.getPerformType(), t.getOperator(), t.getCreateTime(), t.getFinishTime(),
                    t.getExpireTime(), t.getActionUrl(), t.getParentTaskId(), t.getVariable(), t.getVersion()});
        }
        executeBatch(TASK_INSERT, batchArgs, type);
    }

    /**
     * 批量保存任务参与者对象。
     * ORM 分支逐条 persistEntity；非 ORM 分支通过 {@code executeBatch} 一次性提交，减少网络往返。
     */
    public void saveTaskActors(List<TaskActor> taskActors) {
        if (taskActors == null || taskActors.isEmpty()) return;
        if (isORM()) {
            for (TaskActor ta : taskActors) persistEntity(ta);
            return;
        }
        List<Object[]> batchArgs = new ArrayList<Object[]>(taskActors.size());
        int[] type = new int[]{Types.VARCHAR, Types.VARCHAR};
        for (TaskActor ta : taskActors) {
            batchArgs.add(new Object[]{ta.getTaskId(), ta.getActorId()});
        }
        executeBatch(TASK_ACTOR_INSERT, batchArgs, type);
    }

    public void updateTask(Task task) {
        if (isORM()) {
            persistEntity(task);
        } else {
            Object[] args = new Object[]{task.getFinishTime(), task.getOperator(), task.getVariable(), task.getExpireTime(), task.getActionUrl(), task.getId(), task.getVersion()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.INTEGER};
            executeSql(TASK_UPDATE, args, type);
        }
    }

    public void deleteTask(Task task) {
        if (!isORM()) {
            Object[] args = new Object[]{task.getId()};
            int[] type = new int[]{Types.VARCHAR};
            executeSql(TASK_ACTOR_DELETE, args, type);
            executeSql(TASK_DELETE, args, type);
        }
    }

    public Task getTask(String taskId) {
        return queryObject(Task.class, QUERY_TASK + " where id = ?", taskId);
    }

    public List<Task> getNextActiveTasks(String parentTaskId) {
        return queryList(Task.class, QUERY_TASK + " where parent_Task_Id = ?", parentTaskId);
    }

    public List<Task> getNextActiveTasks(String orderId, String taskName, String parentTaskId) {
        String sql = QUERY_TASK + " where parent_task_id in ( select ht.id from wf_hist_task ht where ht.order_id=? and ht.task_name=? and ht.parent_task_id=? )";
        return queryList(Task.class, sql, orderId, taskName, parentTaskId);
    }

    public List<TaskActor> getTaskActorsByTaskId(String taskId) {
        return queryList(TaskActor.class, QUERY_TASK_ACTOR + " where task_Id = ?", taskId);
    }

    public List<Task> getActiveTasks(Page<Task> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder(QUERY_TASK);
        boolean isFetchActor = filter.getOperators() != null && filter.getOperators().length > 0;
        if (isFetchActor) {
            sql.append(" left join wf_task_actor ta on ta.task_id = id ");
        }
        sql.append(" where 1=1 ");
        List<Object> paramList = new java.util.ArrayList<>();
        if (StringHelper.isNotEmpty(filter.getOrderId())) {
            sql.append(" and order_Id = ? ");
            paramList.add(filter.getOrderId());
        }
        if (filter.getExcludedIds() != null && filter.getExcludedIds().length > 0) {
            sql.append(" and id not in(");
            for (int i = 0; i < filter.getExcludedIds().length; i++) {
                sql.append("?,");
                paramList.add(filter.getExcludedIds()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (isFetchActor) {
            sql.append(" and ta.actor_Id in (");
            for (int i = 0; i < filter.getOperators().length; i++) {
                sql.append("?,");
                paramList.add(filter.getOperators()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getNames() != null && filter.getNames().length > 0) {
            sql.append(" and task_Name in (");
            for (int i = 0; i < filter.getNames().length; i++) {
                sql.append("?,");
                paramList.add(filter.getNames()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeStart())) {
            sql.append(" and create_Time >= ? ");
            paramList.add(filter.getCreateTimeStart());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeEnd())) {
            sql.append(" and create_Time <= ? ");
            paramList.add(filter.getCreateTimeEnd());
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.DESC);
            filter.setOrderBy("create_Time");
        }
        return queryList(page, filter, Task.class, sql.toString(), paramList.toArray());
    }

    public void removeTaskActor(String taskId, String... actors) {
        if (!isORM()) {
            for (String actorId : actors) {
                int[] type = new int[]{Types.VARCHAR, Types.VARCHAR};
                executeSql(TASK_ACTOR_REDUCE, new Object[]{taskId, actorId}, type);
            }
        }
    }

    /* ===================== order / ccorder 实体 ===================== */

    public void saveOrder(Order order) {
        if (isORM()) {
            persistEntity(order);
        } else {
            Object[] args = new Object[]{order.getId(), order.getProcessId(), order.getCreator(), order.getCreateTime(), order.getParentId(),
                    order.getParentNodeName(), order.getExpireTime(), order.getLastUpdateTime(), order.getLastUpdator(), order.getOrderNo(),
                    order.getVariable(), order.getVersion()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                    Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.INTEGER};
            executeSql(ORDER_INSERT, args, type);
        }
    }

    public void updateOrder(Order order) {
        if (isORM()) {
            persistEntity(order);
        } else {
            Object[] args = new Object[]{order.getLastUpdator(), order.getLastUpdateTime(), order.getVariable(), order.getExpireTime(), order.getId(), order.getVersion()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.INTEGER};
            executeSql(ORDER_UPDATE, args, type);
        }
    }

    public void deleteOrder(Order order) {
        if (!isORM()) {
            executeSql(ORDER_DELETE, new Object[]{order.getId()}, new int[]{Types.VARCHAR});
        }
    }

    public void saveCCOrder(CCOrder ccorder) {
        if (isORM()) {
            persistEntity(ccorder);
        } else {
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.INTEGER};
            executeSql(CCORDER_INSERT, new Object[]{ccorder.getOrderId(), ccorder.getActorId(),
                    ccorder.getCreator(), ccorder.getCreateTime(), ccorder.getStatus()}, type);
        }
    }

    public void updateCCOrder(CCOrder ccorder) {
        if (isORM()) {
            persistEntity(ccorder);
        } else {
            Object[] args = new Object[]{ccorder.getStatus(), ccorder.getFinishTime(), ccorder.getOrderId(), ccorder.getActorId()};
            int[] type = new int[]{Types.INTEGER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR};
            executeSql(CCORDER_UPDATE, args, type);
        }
    }

    public void deleteCCOrder(CCOrder ccorder) {
        if (!isORM()) {
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR};
            executeSql(CCORDER_DELETE, new Object[]{ccorder.getOrderId(), ccorder.getActorId()}, type);
        }
    }

    public void updateOrderVariable(Order order) {
        updateOrder(order);
        HistoryOrder hist = getHistOrder(order.getId());
        hist.setVariable(order.getVariable());
        updateHistory(hist);
    }

    public Order getOrder(String orderId) {
        return queryObject(Order.class, QUERY_ORDER + " where id = ?", orderId);
    }

    public List<CCOrder> getCCOrder(String orderId, String... actorIds) {
        StringBuilder where = new StringBuilder(QUERY_CCORDER);
        where.append(" where 1 = 1 ");
        if (StringHelper.isNotEmpty(orderId)) {
            where.append(" and order_Id = ?");
        }
        if (actorIds != null && actorIds.length > 0) {
            where.append(" and actor_Id in (");
            where.append(String.join(",", java.util.Collections.nCopies(actorIds.length, "?")));
            where.deleteCharAt(where.length() - 1);
            where.append(") ");
        }
        return queryList(CCOrder.class, where.toString(), Stream.concat(Stream.of(orderId), Stream.of(actorIds))
                .toArray(String[]::new));
    }

    public List<Order> getActiveOrders(Page<Order> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder(QUERY_ORDER);
        sql.append(" left join wf_process p on p.id = o.process_id ");
        sql.append(" where 1=1 ");
        List<Object> paramList = new java.util.ArrayList<>();
        if (filter.getOperators() != null && filter.getOperators().length > 0) {
            sql.append(" and o.creator in(");
            for (int i = 0; i < filter.getOperators().length; i++) {
                sql.append("?,");
                paramList.add(filter.getOperators()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getNames() != null && filter.getNames().length > 0) {
            sql.append(" and p.name in(");
            for (int i = 0; i < filter.getNames().length; i++) {
                sql.append("?,");
                paramList.add(filter.getNames()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (StringHelper.isNotEmpty(filter.getProcessId())) {
            sql.append(" and o.process_Id = ? ");
            paramList.add(filter.getProcessId());
        }
        if (StringHelper.isNotEmpty(filter.getDisplayName())) {
            sql.append(" and p.display_Name like ?");
            paramList.add("%" + filter.getDisplayName() + "%");
        }
        if (StringHelper.isNotEmpty(filter.getProcessType())) {
            sql.append(" and p.type = ? ");
            paramList.add(filter.getProcessType());
        }
        if (StringHelper.isNotEmpty(filter.getParentId())) {
            sql.append(" and o.parent_Id = ? ");
            paramList.add(filter.getParentId());
        }
        if (filter.getExcludedIds() != null && filter.getExcludedIds().length > 0) {
            sql.append(" and o.id not in(");
            for (int i = 0; i < filter.getExcludedIds().length; i++) {
                sql.append("?,");
                paramList.add(filter.getExcludedIds()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeStart())) {
            sql.append(" and o.create_Time >= ? ");
            paramList.add(filter.getCreateTimeStart());
        }
        if (StringHelper.isNotEmpty(filter.getCreateTimeEnd())) {
            sql.append(" and o.create_Time <= ? ");
            paramList.add(filter.getCreateTimeEnd());
        }
        if (StringHelper.isNotEmpty(filter.getOrderNo())) {
            sql.append(" and o.order_No = ? ");
            paramList.add(filter.getOrderNo());
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.DESC);
            filter.setOrderBy("o.create_Time");
        }
        return queryList(page, filter, Order.class, sql.toString(), paramList.toArray());
    }

    /* ===================== process 实体 ===================== */

    public void saveProcess(Process process) {
        if (isORM()) {
            persistEntity(process);
            if (process.getContent() != null) {
                Object[] blobArgs = new Object[]{process.getContent(), process.getId()};
                int[] blobTypes = new int[]{Types.VARBINARY, Types.VARCHAR};
                executeSql(PROCESS_UPDATE_BLOB, blobArgs, blobTypes);
            }
        } else {
            Object[] args = new Object[]{process.getId(), process.getName(), process.getDisplayName(), process.getType(),
                    process.getInstanceUrl(), process.getState(), process.getVersion(), process.getCreateTime(), process.getCreator()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.INTEGER,
                    Types.VARCHAR, Types.INTEGER, Types.INTEGER, Types.VARCHAR, Types.VARCHAR};
            executeSql(PROCESS_INSERT, args, type);
            if (process.getContent() != null) {
                Object[] blobArgs = new Object[]{process.getContent(), process.getId()};
                int[] blobTypes = new int[]{Types.VARBINARY, Types.VARCHAR};
                executeSql(PROCESS_UPDATE_BLOB, blobArgs, blobTypes);
            }
        }
    }

    public void updateProcess(Process process) {
        if (isORM()) {
            persistEntity(process);
            if (process.getContent() != null) {
                Object[] blobArgs = new Object[]{process.getContent(), process.getId()};
                int[] blobTypes = new int[]{Types.VARBINARY, Types.VARCHAR};
                executeSql(PROCESS_UPDATE_BLOB, blobArgs, blobTypes);
            }
        } else {
            Object[] args = new Object[]{process.getName(), process.getDisplayName(), process.getState(),
                    process.getInstanceUrl(), process.getCreateTime(), process.getCreator(), process.getId()};
            int[] type = new int[]{Types.VARCHAR, Types.VARCHAR, Types.INTEGER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR};
            executeSql(PROCESS_UPDATE, args, type);
            if (process.getContent() != null) {
                Object[] blobArgs = new Object[]{process.getContent(), process.getId()};
                int[] blobTypes = new int[]{Types.VARBINARY, Types.VARCHAR};
                executeSql(PROCESS_UPDATE_BLOB, blobArgs, blobTypes);
            }
        }
    }

    public void deleteProcess(Process process) {
        if (!isORM()) {
            executeSql(PROCESS_DELETE, new Object[]{process.getId()}, new int[]{Types.VARCHAR});
        }
    }

    public void updateProcessType(String id, String type) {
        if (isORM()) {
            Process process = getProcess(id);
            process.setType(type);
            persistEntity(process);
        } else {
            Object[] args = new Object[]{type, id};
            int[] types = new int[]{Types.VARCHAR, Types.VARCHAR};
            executeSql(PROCESS_UPDATE_TYPE, args, types);
        }
    }

    public Process getProcess(String id) {
        return queryObject(Process.class, QUERY_PROCESS + " where id = ?", id);
    }

    public List<Process> getProcesss(Page<Process> page, QueryFilter filter) {
        StringBuilder sql = new StringBuilder(QUERY_PROCESS);
        sql.append(" where 1=1 ");
        List<Object> paramList = new java.util.ArrayList<>();
        if (filter.getNames() != null && filter.getNames().length > 0) {
            sql.append(" and name in(");
            for (int i = 0; i < filter.getNames().length; i++) {
                sql.append("?,");
                paramList.add(filter.getNames()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (filter.getVersion() != null) {
            sql.append(" and version = ? ");
            paramList.add(filter.getVersion());
        }
        if (filter.getState() != null) {
            sql.append(" and state = ? ");
            paramList.add(filter.getState());
        }
        if (StringHelper.isNotEmpty(filter.getDisplayName())) {
            sql.append(" and display_Name like ? ");
            paramList.add("%" + filter.getDisplayName() + "%");
        }
        if (StringHelper.isNotEmpty(filter.getProcessType())) {
            sql.append(" and type = ? ");
            paramList.add(filter.getProcessType());
        }
        if (filter.getOperators() != null && filter.getOperators().length > 0) {
            sql.append(" and creator in(");
            for (int i = 0; i < filter.getOperators().length; i++) {
                sql.append("?,");
                paramList.add(filter.getOperators()[i]);
            }
            sql.deleteCharAt(sql.length() - 1);
            sql.append(") ");
        }
        if (!filter.isOrderBySetted()) {
            filter.setOrder(QueryFilter.ASC);
            filter.setOrderBy("name");
        }
        return queryList(page, filter, Process.class, sql.toString(), paramList.toArray());
    }

    public Integer getLatestProcessVersion(String name) {
        return queryObject(Integer.class, QUERY_VERSION + " where name = ?", name);
    }
}
