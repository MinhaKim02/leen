-- 첫 메일 전에 정하는 제안 내용.
-- 제품과 홍보 영상은 같은 캠페인의 후보 모두에게 같으니 캠페인에, 제안 가격은 사람마다 다르니 후보에 둔다
alter table campaign add column product_name varchar(200);
alter table campaign add column product_url varchar(500);
alter table campaign add column video_url varchar(500);
alter table shortlist_item add column offer_amount bigint;          -- 영상 1개 제안 가격
alter table shortlist_item add column offer_currency varchar(3);    -- USD | JPY
