package skaro.pokeapi.resource.evolutionchain;

import skaro.pokeapi.resource.NamedApiResource;
import skaro.pokeapi.resource.PokeApiResource;
import skaro.pokeapi.resource.item.Item;

/**
 * Recurso sin nombre en PokéAPI (se pide por id). Implementa {@link PokeApiResource} para poder
 * pedirse con el cliente tipado, como el resto de los endpoints registrados.
 */
public class EvolutionChain implements PokeApiResource {

	private Integer id;
	private NamedApiResource<Item> item;
	private ChainLink chain;
	
	@Override
	public Integer getId() {
		return id;
	}
	public void setId(Integer id) {
		this.id = id;
	}
	/** Las cadenas evolutivas no tienen nombre en PokéAPI: siempre {@code null}. */
	@Override
	public String getName() {
		return null;
	}
	public NamedApiResource<Item> getItem() {
		return item;
	}
	public void setItem(NamedApiResource<Item> item) {
		this.item = item;
	}
	public ChainLink getChain() {
		return chain;
	}
	public void setChain(ChainLink chain) {
		this.chain = chain;
	}
	
}
