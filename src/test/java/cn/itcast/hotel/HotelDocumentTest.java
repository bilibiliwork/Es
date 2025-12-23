package cn.itcast.hotel;

import cn.itcast.hotel.pojo.Hotel;
import cn.itcast.hotel.pojo.HotelDoc;
import cn.itcast.hotel.service.IHotelService;
import com.alibaba.fastjson.JSON;
import org.apache.http.HttpHost;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.Aggregations;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightBuilder;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightField;
import org.elasticsearch.search.sort.SortOrder;
import org.elasticsearch.search.suggest.Suggest;
import org.elasticsearch.search.suggest.SuggestBuilder;
import org.elasticsearch.search.suggest.SuggestBuilders;
import org.elasticsearch.search.suggest.completion.CompletionSuggestion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.util.CollectionUtils;

import java.io.IOException;
import java.util.List;
import java.util.Map;


@SpringBootTest   //如果需要ioc容器里面的bean，则需要此注解
public class HotelDocumentTest {

    @Autowired
    private IHotelService hotelService;

    //创建文档的对象
    private RestHighLevelClient client;

    @Test
    void testInit(){
        System.out.println(client);
    }




    //增加文档
    @Test
    void testAddDocument() throws IOException {
        //根据id查询酒店数据
        Hotel hotel = hotelService.getById(61083);
        //转换为索引库格式
        HotelDoc hotelDoc = new HotelDoc(hotel);
        //准备Request对象
        IndexRequest request = new IndexRequest("hotel").id(hotel.getId().toString());
        //准备Json文档
        request.source(JSON.toJSONString(hotelDoc),XContentType.JSON);
        //发送请求
        client.index(request,RequestOptions.DEFAULT);
    }



    //获取文档内容
    @Test
    void testGetDocument() throws IOException {

        GetRequest request = new GetRequest("hotel","61083");
        GetResponse getResponse = client.get(request,RequestOptions.DEFAULT);
        String json = getResponse.getSourceAsString();

        System.out.println(json);
    }



     //更新数据库
    @Test
    void testUpdateDocument() throws IOException {
        UpdateRequest request = new UpdateRequest("hotel","61083");
        request.doc(
                "price","555",
                "starName","四钻"
        );
        client.update(request,RequestOptions.DEFAULT);
    }

    //删除文档
    @Test
    void testDeleteDocument() throws IOException {
        DeleteRequest request = new DeleteRequest("hotel","61083");
        client.delete(request,RequestOptions.DEFAULT);
    }

    //批量添加酒店数据
    @Test
    void testBulkRequest() throws IOException{
        //批量查询酒店数据
        List<Hotel> hotels = hotelService.list();

        //创建Request
        BulkRequest request  = new BulkRequest();
        //准备参数，添加多个新增的Request
        for (Hotel hotel : hotels){
            // 转换为文档类型HotelDoc
            HotelDoc hotelDoc = new HotelDoc(hotel);
            //创建新增文档的Request对象
            request.add(new IndexRequest("hotel")
                    .id(hotelDoc.getId().toString())
                    .source(JSON.toJSONString(hotelDoc),XContentType.JSON));
        }
        //发送请求
        client.bulk(request,RequestOptions.DEFAULT);
    }


    //搜索所有文档内容
    @Test
    void searchRequest() throws IOException {
        SearchRequest request = new SearchRequest("hotel");
        request.source().query(QueryBuilders.matchAllQuery());
        SearchResponse response = client.search(request, RequestOptions.DEFAULT);
        handleResponse(response);
    }

    //match搜索指定条件文档
    @Test
    void searchMatch() throws IOException {
        SearchRequest request = new SearchRequest("hotel");
        request.source().query(QueryBuilders.matchQuery("all","如家"));
        SearchResponse response = client.search(request, RequestOptions.DEFAULT);

        handleResponse(response);
    }


    //Bool搜索文档
    @Test
    void searchBool() throws IOException {
        SearchRequest request = new SearchRequest("hotel");
        BoolQueryBuilder boolquery = new BoolQueryBuilder();
        boolquery.must(QueryBuilders.termQuery("city","上海"));
        boolquery.filter(QueryBuilders.rangeQuery("price").lte(250));
        request.source().query(boolquery);
        SearchResponse response = client.search(request, RequestOptions.DEFAULT);

        handleResponse(response);
    }


    //分页搜索文档
    @Test
    void searchPageAndSort() throws IOException {
        SearchRequest request = new SearchRequest("hotel");
        request.source().query(QueryBuilders.matchAllQuery());
        request.source().sort("price", SortOrder.ASC);
        request.source().from(0).size(5);
        SearchResponse response = client.search(request, RequestOptions.DEFAULT);

        handleResponse(response);
    }


    //高亮搜索结果
    @Test
    void searchHighlight() throws IOException {
        SearchRequest request = new SearchRequest("hotel");
        request.source().query(QueryBuilders.matchQuery("all","如家"));
        request.source().highlighter(new HighlightBuilder().field("name").requireFieldMatch(false));
        SearchResponse response = client.search(request, RequestOptions.DEFAULT);

        handleResponse(response);
    }


    //聚合搜索文档
    @Test
    void testAggregation() throws IOException {
        //准备Request
        SearchRequest request = new SearchRequest("hotel");
        //准备DSL
        //设置size
        request.source().size(0);
        //聚合
        request.source().aggregation(AggregationBuilders
                .terms("brandAgg")
                .field("brand").size(20)
        );
        //发出请求
        SearchResponse response = client.search(request,RequestOptions.DEFAULT);
        //解析结果
        Aggregations aggregations = response.getAggregations();
        //根据聚合名称获取聚合结果
        Terms brandTerms = aggregations.get("brandAgg");
        //获取buckets
        List<? extends Terms.Bucket> buckets = brandTerms.getBuckets();
        //遍历
        for (Terms.Bucket bucket: buckets){
            //获取key
            String key = bucket.getKeyAsString();
            System.out.println(key);
        }
    }


    //自动补全文档
    @Test
    void testSuggest() throws IOException {
        //准备Request
        SearchRequest request = new SearchRequest("hotel");
        //准备DSL
        request.source().suggest(new SuggestBuilder().addSuggestion(
                "MyQuery",
                SuggestBuilders.completionSuggestion("suggestion")
                        .prefix("h")
                        .skipDuplicates(true)
                        .size(10)
        ));
        //发起请求
        SearchResponse response = client.search(request,RequestOptions.DEFAULT);
        //解析结果
        Suggest suggest = response.getSuggest();
        CompletionSuggestion suggestions = suggest.getSuggestion("MyQuery");
        List<CompletionSuggestion.Entry.Option> options = suggestions.getOptions();
        for (CompletionSuggestion.Entry.Option option : options){
            String text = option.getText().toString();
            System.out.println(text);
        }
    }

    //解析结果的函数
    private void handleResponse(SearchResponse response) {
        //解析结果
        SearchHits searchHits = response.getHits();
        //查询的总条数
        long total = searchHits.getTotalHits().value;
        //查询的结果数组
        SearchHit[] hits = searchHits.getHits();
        for (SearchHit hit : hits){
            String json = hit.getSourceAsString();
            //反序列化
            HotelDoc hotelDoc = JSON.parseObject(json, HotelDoc.class);
            //获取高亮结果
            Map<String, HighlightField> highlightFields = hit.getHighlightFields();
            if (!CollectionUtils.isEmpty(highlightFields)) {
                // 根据字段名获取高亮结果
                HighlightField highlightField = highlightFields.get("name");
                if(highlightField != null) {
                    //获取高亮值
                    String name = highlightField.getFragments().toString();
                    //覆盖非高亮结果
                    hotelDoc.setName(name);
                }
            }
            //打印
            System.out.println(hotelDoc);
        }
        System.out.println(response);
    }



    @BeforeEach
    void setUp(){
        this.client = new RestHighLevelClient(RestClient.builder(
                HttpHost.create("http://192.168.101.128:9200")));
    }

    @AfterEach
    void tearDown() throws IOException{
        this.client.close();
    }


}
