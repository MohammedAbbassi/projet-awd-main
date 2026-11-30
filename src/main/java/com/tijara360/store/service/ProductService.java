package com.tijara360.store.service;

import com.tijara360.store.config.RabbitConfig;
import com.tijara360.store.dto.*;
import com.tijara360.store.entity.*;
import com.tijara360.store.event.ProductCreatedEvent;
import com.tijara360.store.repository.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
 private final ProductRepository products; private final StoreRepository stores;
 private final CategoryRepository categories; private final RabbitTemplate rabbit;
 public ProductService(ProductRepository p, StoreRepository s, CategoryRepository c, RabbitTemplate r){
  products=p; stores=s; categories=c; rabbit=r;
 }
 @Transactional
 public ProductResponse create(Long storeId, ProductRequest req){
  Store store=stores.findById(storeId).orElseThrow(()->new NotFoundException("Boutique introuvable: "+storeId));
  Product p=new Product(); p.setTitle(req.title()); p.setPrice(req.price()); p.setDescription(req.description());
  p.setImageUrl(req.imageUrl()); p.setStore(store);
  if(req.categoryId()!=null) p.setCategory(categories.findByIdAndStoreId(req.categoryId(),storeId)
    .orElseThrow(()->new NotFoundException("Catégorie introuvable dans cette boutique")));
  Product saved=products.save(p);
  try { rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.PRODUCT_CREATED_KEY,
    ProductCreatedEvent.of(saved.getId(), storeId, saved.getPrice())); }
  catch (Exception ignored) { /* L'API reste disponible si RabbitMQ n'est pas démarré. */ }
  return ProductResponse.from(saved);
 }
 @Transactional(readOnly=true)
 public Page<ProductResponse> list(Long storeId, Long categoryId, int page, int size){
  if(!stores.existsById(storeId)) throw new NotFoundException("Boutique introuvable: "+storeId);
  Pageable pageable=PageRequest.of(page, size, Sort.by("id").descending());
  Page<Product> result=categoryId==null?products.findByStoreId(storeId,pageable):
    products.findByStoreIdAndCategoryId(storeId,categoryId,pageable);
  return result.map(ProductResponse::from);
 }
 @Transactional
 public ProductResponse update(Long id, ProductUpdateRequest req){
  Product p=products.findById(id).orElseThrow(()->new NotFoundException("Produit introuvable: "+id));
  p.setTitle(req.title()); p.setPrice(req.price()); p.setStatus(req.status());
  p.setDescription(req.description()); p.setImageUrl(req.imageUrl());
  if(req.categoryId()==null) p.setCategory(null);
  else p.setCategory(categories.findByIdAndStoreId(req.categoryId(),p.getStore().getId())
    .orElseThrow(()->new NotFoundException("Catégorie introuvable dans cette boutique")));
  return ProductResponse.from(products.save(p));
 }
 public void delete(Long id){ if(!products.existsById(id)) throw new NotFoundException("Produit introuvable: "+id); products.deleteById(id); }
}
