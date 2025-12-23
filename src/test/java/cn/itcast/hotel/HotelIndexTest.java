package cn.itcast.hotel;

import org.apache.http.HttpHost;
import org.elasticsearch.action.admin.indices.delete.DeleteIndexRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.common.xcontent.XContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static cn.itcast.hotel.Constants.HotelConstants.MAPPING_TEMPLATE;

public class HotelIndexTest {
    //操作索引库的对象
    private RestHighLevelClient client;

    @Test
    void testInit(){
        System.out.println(client);
    }

    @Test
    void testCreate() throws IOException {
        //创建request对象
        CreateIndexRequest request = new CreateIndexRequest("hotel");
        //请求参数MAPPING_TEMPLATE是静态常量字符串，内容是dsl的语句
        request.source(MAPPING_TEMPLATE, XContentType.JSON);
        //发起请求
        client.indices().create(request, RequestOptions.DEFAULT);

    }



    @Test
    void testDelete() throws IOException {
        //删除request对象
        DeleteIndexRequest request = new DeleteIndexRequest("hotel");
        //发起请求
        client.indices().delete(request, RequestOptions.DEFAULT);

    }

    @Test
    void testInit1() throws IOException {
        //判断request对象是否存在
        GetIndexRequest request = new GetIndexRequest("hotel");
        //发起请求
        boolean exists = client.indices().exists(request, RequestOptions.DEFAULT);
        System.err.println(exists ? "索引库已经存在":"索引库不存在");
    }

    @BeforeEach
    void setUp(){
        this.client = new RestHighLevelClient(RestClient.builder(
                HttpHost.create("http://10.67.104.100:9200")));
    }

    @AfterEach
    void tearDown() throws IOException{
        this.client.close();
    }
}
